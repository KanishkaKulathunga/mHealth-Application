import os
import numpy as np
import tensorflow as tf
from PIL import Image
import io


def load_and_predict_skin_disease(img_data):

    try:
        # Define the path to the saved model
        MODEL_PATH = 'skin_disease_model'
        MODEL_FILE = 'best_model.keras'

        # Load the trained model
        model = tf.keras.models.load_model(os.path.join(MODEL_PATH, MODEL_FILE))

        # Class names
        class_names = [
            'AK', 'BCC', 'BKL', 'DF', 'HL', 'MEL', 'NV', 'SCC', 'VASC'
        ]

        # Load and preprocess the image
        img = Image.open(io.BytesIO(img_data)).convert('RGB')
        img = img.resize((224, 224), Image.Resampling.LANCZOS)
        img_array = np.array(img)
        img_array = tf.expand_dims(img_array, 0)  # Create a batch

        # Make a prediction
        predictions = model.predict(img_array)
        score = tf.nn.softmax(predictions[0])
        predicted_class_index = np.argmax(score)

        predicted_class = class_names[predicted_class_index]
        confidence = float(np.max(score))

        result = {
            'predicted_class': predicted_class,
            'confidence': confidence
        }

        return result, 200

    except FileNotFoundError:
        return {'error': 'A required model file was not found. Please check the model path.'}, 500
    except Exception as e:
        return {'error': f'An unexpected error occurred: {e}'}, 500


# Example usage for testing (not part of the Flask app)
if __name__ == '__main__':
    # This is for demonstration and assumes a test image file exists.
    # Replace 'path/to/your/image.jpg' with a valid path for testing.
    # To test this, you must have the 'skin_disease_model' directory with 'best_model.keras'.

    # Example using a dummy image to demonstrate flow
    dummy_image = np.zeros((224, 224, 3), dtype=np.uint8)
    dummy_pil_img = Image.fromarray(dummy_image)

    import io

    dummy_byte_stream = io.BytesIO()
    dummy_pil_img.save(dummy_byte_stream, format='JPEG')
    dummy_byte_stream.seek(0)

    # Assuming model and directory exist for this test to pass
    try:
        prediction, status = load_and_predict_skin_disease(dummy_byte_stream.read())
        print(f"Status: {status}")
        print(f"Prediction: {prediction}")
    except Exception as e:
        print(f"Test failed with error: {e}")
