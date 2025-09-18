# predict_diabetes.py
import joblib
import numpy as np
import pandas as pd
import os


def load_and_predict_diabetes(input_data):

    try:
        # Define the path to the saved model and scaler
        MODEL_PATH = 'diabetes_risk_model'

        # Load the SVC model
        scaler = joblib.load(os.path.join(MODEL_PATH, 'diabetes_scaler.joblib'))
        svc_model = joblib.load(os.path.join(MODEL_PATH, 'best_model_SVC.joblib'))

        feature_order = [
            'Age', 'Gender', 'Polyuria', 'Polydipsia', 'sudden weight loss',
            'weakness', 'Polyphagia', 'Genital thrush', 'visual blurring',
            'Itching', 'Irritability', 'delayed healing', 'partial paresis',
            'muscle stiffness', 'Alopecia', 'Obesity'
        ]

        # Convert the single input dict to a DataFrame
        input_df = pd.DataFrame([input_data])

        # Reorder columns to match the training data
        input_df = input_df[feature_order]

        # Scale the new data using the loaded scaler
        scaled_data = scaler.transform(input_df)

        # Make a prediction
        prediction = svc_model.predict(scaled_data)[0]

        # Get the probability scores
        probability = svc_model.predict_proba(scaled_data)[0]

        # Map the prediction back to a human-readable label
        predicted_class = 'Positive' if prediction == 1 else 'Negative'

        # Create a dictionary with the results
        result = {
            'predicted_class': predicted_class,
            'confidence': {
                'Negative': float(probability[0]),
                'Positive': float(probability[1])
            }
        }

        return result, 200

    except FileNotFoundError:
        return {'error': 'A required model file was not found. Please check the model path.'}, 500
    except KeyError as e:
        return {'error': f'Missing feature in input data: {e}. Please provide all 16 features.'}, 400
    except Exception as e:
        return {'error': f'An unexpected error occurred: {e}'}, 500


# Example usage (for testing purposes, not part of the Flask app)
if __name__ == '__main__':
    # Create a dummy patient data dictionary
    test_patient = {
        'Age': 45, 'Gender': 1, 'Polyuria': 1, 'Polydipsia': 1,
        'sudden weight loss': 1, 'weakness': 0, 'Polyphagia': 1,
        'Genital thrush': 0, 'visual blurring': 1, 'Itching': 1,
        'Irritability': 0, 'delayed healing': 1, 'partial paresis': 0,
        'muscle stiffness': 1, 'Alopecia': 0, 'Obesity': 1
    }

    # Run the prediction
    prediction_result, status_code = load_and_predict_diabetes(test_patient)
    print(f"Status: {status_code}")
    print(f"Prediction: {prediction_result}")