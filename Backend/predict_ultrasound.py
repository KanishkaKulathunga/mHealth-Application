# predict_ultrasound.py
import joblib
import cv2
import numpy as np
import pandas as pd
from skimage.feature import graycomatrix, graycoprops, local_binary_pattern
from skimage.measure import shannon_entropy, label, regionprops
from scipy.stats import skew, kurtosis
import os
import shutil


def extract_shape_features(image_bgr, seg_method='adaptive', use_hist_eq=True, remove_small=500):
    img_gray = cv2.cvtColor(image_bgr, cv2.COLOR_BGR2GRAY)
    if use_hist_eq:
        clahe = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8))
        img_gray = clahe.apply(img_gray)
    img_gray = cv2.medianBlur(img_gray, 5)
    mask = None
    if seg_method == 'otsu':
        _, mask = cv2.threshold(img_gray, 0, 255, cv2.THRESH_BINARY + cv2.THRESH_OTSU)
    elif seg_method == 'adaptive':
        mask = cv2.adaptiveThreshold(img_gray, 255, cv2.ADAPTIVE_THRESH_MEAN_C, cv2.THRESH_BINARY, blockSize=51, C=5)
    else:
        raise ValueError("seg_method must be 'otsu' or 'adaptive'")
    if mask is not None:
        mask = mask.astype(np.uint8)
        mask = cv2.morphologyEx(mask, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5)))
        mask = cv2.morphologyEx(mask, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5)))
    else:
        return 0.0, 0.0, 0.0, 0.0, 0.0, 0.0
    labels = label(mask, connectivity=2)
    props = regionprops(labels)
    area, perimeter, circularity, eccentricity, aspect_ratio, solidity = [0.0] * 6
    if props:
        tumor = max(props, key=lambda x: x.area)
        area = tumor.area
        perimeter = tumor.perimeter
        circularity = (4 * np.pi * area) / (perimeter ** 2) if perimeter > 0 else 0.0
        eccentricity = tumor.eccentricity
        aspect_ratio = (tumor.major_axis_length / tumor.minor_axis_length) if tumor.minor_axis_length > 0 else 0.0
        solidity = tumor.solidity
    return area, float(perimeter), float(circularity), float(eccentricity), float(aspect_ratio), float(solidity)


# Feature Extraction Functions
def extract_texture_features(image_bgr):
    gray = cv2.cvtColor(image_bgr, cv2.COLOR_BGR2GRAY)
    if gray.dtype != np.uint8:
        gray = cv2.normalize(gray, None, 0, 255, cv2.NORM_MINMAX, cv2.CV_8U)
    distances = [1]
    angles = [0]
    if np.all(gray == gray[0, 0]):
        contrast, correlation, energy, homogeneity = 0.0, 0.0, 0.0, 0.0
    else:
        glcm = graycomatrix(gray, distances=distances, angles=angles, levels=256, symmetric=True, normed=True)
        contrast = graycoprops(glcm, 'contrast')[0, 0]
        correlation = graycoprops(glcm, 'correlation')[0, 0]
        energy = graycoprops(glcm, 'energy')[0, 0]
        homogeneity = graycoprops(glcm, 'homogeneity')[0, 0]
    radius = 1
    n_points = 8 * radius
    lbp = local_binary_pattern(gray, n_points, radius, method='uniform')
    lbp_mean = np.mean(lbp)
    lbp_std = np.std(lbp)
    return contrast, correlation, energy, homogeneity, lbp_mean, lbp_std, shannon_entropy(gray)


def extract_intensity_features(image_bgr):
    gray = cv2.cvtColor(image_bgr, cv2.COLOR_BGR2GRAY)
    pixels = gray.flatten()
    mean_val = np.mean(pixels)
    std_val = np.std(pixels)
    skew_val = skew(pixels)
    kurtosis_val = kurtosis(pixels)
    p10 = np.percentile(pixels, 10)
    p25 = np.percentile(pixels, 25)
    p50 = np.percentile(pixels, 50)
    p75 = np.percentile(pixels, 75)
    p90 = np.percentile(pixels, 90)
    IQR = p75 - p25
    return mean_val, std_val, skew_val, kurtosis_val, p10, p25, p50, p75, p90, IQR


def preprocess_image(img_data, target_size=(224, 224)):
    try:
        img_np = np.frombuffer(img_data, np.uint8)
        img = cv2.imdecode(img_np, cv2.IMREAD_COLOR)
        if img is None:
            raise ValueError("Could not decode image from data.")
        img = cv2.resize(img, target_size)
        lab = cv2.cvtColor(img, cv2.COLOR_BGR2LAB)
        l, a, b = cv2.split(lab)
        clahe = cv2.createCLAHE(clipLimit=2.0, tileGridSize=(8, 8))
        l_clahe = clahe.apply(l)
        lab_clahe = cv2.merge((l_clahe, a, b))
        img_clahe = cv2.cvtColor(lab_clahe, cv2.COLOR_LAB2BGR)
        img_denoised = cv2.GaussianBlur(img_clahe, (5, 5), 0)
        img_denoised = cv2.medianBlur(img_denoised, 3)
        return img_denoised
    except Exception as e:
        print(f"Error during preprocessing: {e}")
        return None


def extract_all_features(image_bgr):
    try:
        if image_bgr is None:
            return None
        texture_feats = extract_texture_features(image_bgr)
        intensity_feats = extract_intensity_features(image_bgr)
        shape_feats = extract_shape_features(image_bgr)
        feature_dict = {
            'contrast': texture_feats[0],
            'correlation': texture_feats[1],
            'energy': texture_feats[2],
            'homogeneity': texture_feats[3],
            'lbp_mean': texture_feats[4],
            'lbp_std': texture_feats[5],
            'entropy': texture_feats[6],
            'brightness_mean': intensity_feats[0],
            'brightness_std': intensity_feats[1],
            'skewness': intensity_feats[2],
            'kurtosis': intensity_feats[3],
            'p10': intensity_feats[4],
            'p25': intensity_feats[5],
            'p50': intensity_feats[6],
            'p75': intensity_feats[7],
            'p90': intensity_feats[8],
            'IQR': intensity_feats[9],
            'area': shape_feats[0],
            'perimeter': shape_feats[1],
            'circularity': shape_feats[2],
            'eccentricity': shape_feats[3],
            'aspect_ratio': shape_feats[4],
            'solidity': shape_feats[5]
        }
        return feature_dict
    except Exception as e:
        print(f"Error during feature extraction: {e}")
        return None


def load_models_and_predict(image_data):
    try:

        MODEL_PATH = 'breast_cancer_model'

        # Load the models and transformers
        scaler = joblib.load(os.path.join(MODEL_PATH, 'scaler.joblib'))
        le = joblib.load(os.path.join(MODEL_PATH, 'label_encoder.joblib'))
        stacking_clf = joblib.load(os.path.join(MODEL_PATH, 'stacking_classifier.joblib'))

        # Preprocess the image from raw data
        preprocessed_img = preprocess_image(image_data)
        if preprocessed_img is None:
            return {'error': 'Could not preprocess the image.'}, 400

        # Extract features
        features = extract_all_features(preprocessed_img)
        if features is None:
            return {'error': 'Could not extract features from the image.'}, 400

        # Convert to DataFrame for scaling
        df_features = pd.DataFrame([features])

        # Scale the features
        features_scaled = scaler.transform(df_features)

        # Make a prediction
        prediction = stacking_clf.predict(features_scaled)

        # Get the confidence scores
        confidence_scores = stacking_clf.predict_proba(features_scaled)[0]

        # Inverse transform the prediction to get the original class name
        predicted_class_encoded = int(prediction[0])
        predicted_class_name = le.inverse_transform([predicted_class_encoded])[0]

        # Create a dictionary of class names and their confidence scores
        class_names = list(le.classes_)
        confidence = {class_names[i]: float(confidence_scores[i]) for i in range(len(class_names))}

        return {
            'predicted_class': predicted_class_name,
            'confidence': confidence
        }, 200

    except FileNotFoundError as e:
        print(f"Model file not found: {e}")
        return {
            'error': f'A required model file was not found. Please ensure all model files are in the {MODEL_PATH} directory.'}, 500
    except Exception as e:
        print(f"An unexpected error occurred: {e}")
        return {'error': 'An internal server error occurred.'}, 500


# To run this script and test it locally, you can create a dummy image and call the function.
# Example usage (not part of the Flask app, for testing only):
if __name__ == '__main__':
    # Create a dummy image for testing
    dummy_image = np.zeros((224, 224, 3), dtype=np.uint8)
    dummy_image_data = cv2.imencode('.png', dummy_image)[1].tobytes()

    # Run the prediction
    result, status = load_models_and_predict(dummy_image_data)
    print(f"Status: {status}")
    print(f"Result: {result}")