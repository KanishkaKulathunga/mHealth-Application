import joblib
import pandas as pd
import os


def load_and_predict_heart_disease(input_data):

    try:
        # Define the path to the saved model and scaler
        MODEL_PATH = 'heart_disease_risk_model'

        # Load the best trained stacking classifier and the scaler
        scaler = joblib.load(os.path.join(MODEL_PATH, 'heart_disease_scaler.joblib'))
        stacking_classifier = joblib.load(os.path.join(MODEL_PATH, 'stacking_classifier_model.joblib'))

        # Define the columns
        feature_order = [
            'High_BP', 'High_Cholesterol', 'Diabetes', 'Smoking', 'Obesity',
            'Sedentary_Lifestyle', 'Family_History', 'Chronic_Stress', 'Gender', 'Age',
            'Risk_Factor_Score'
        ]

        # Convert the incoming data into a pandas DataFrame
        input_data_df = pd.DataFrame([input_data])

        # Recreate 'Risk_Factor_Score' from the input data
        risk_factor_cols = [
            "High_BP", "High_Cholesterol", "Diabetes", "Smoking",
            "Obesity", "Sedentary_Lifestyle", "Family_History", "Chronic_Stress"
        ]

        # Add the 'Risk_Factor_Score' feature
        input_data_df['Risk_Factor_Score'] = input_data_df[
            [col for col in risk_factor_cols if col in input_data_df.columns]
        ].sum(axis=1)

        # Drop the high-correlation symptom features
        high_corr_features = [
            "Chest_Pain", "Shortness_of_Breath", "Fatigue", "Palpitations",
            "Dizziness", "Swelling", "Pain_Arms_Jaw_Back", "Cold_Sweats_Nausea"
        ]
        input_data_df = input_data_df.drop(columns=[col for col in high_corr_features if col in input_data_df.columns])

        input_data_df = input_data_df.reindex(columns=feature_order, fill_value=0)

        # Scale the features using the loaded scaler
        scaled_data = scaler.transform(input_data_df)

        # Make a prediction with the stacking classifier
        prediction = stacking_classifier.predict(scaled_data)[0]
        prediction_proba = stacking_classifier.predict_proba(scaled_data)[0]

        # Convert prediction to a readable string
        risk_label = "High Risk" if prediction == 1 else "Low Risk"

        # Prepare the response
        result = {
            'predicted_class': risk_label,
            'confidence': {
                'Low Risk': float(prediction_proba[0]),
                'High Risk': float(prediction_proba[1])
            }
        }

        return result, 200

    except FileNotFoundError:
        return {'error': 'A required model file was not found. Please check the model path.'}, 500
    except KeyError as e:
        return {'error': f'Missing feature in input data: {e}.'}, 400
    except Exception as e:
        return {'error': f'An unexpected error occurred: {e}'}, 500


# Example usage for testing
if __name__ == '__main__':
    # Corrected example test data matching the feature set.
    test_patient = {
        'Age': 60, 'High_BP': 1, 'High_Cholesterol': 1, 'Diabetes': 1, 'Smoking': 1,
        'Obesity': 1, 'Sedentary_Lifestyle': 0, 'Family_History': 1,
        'Chronic_Stress': 1, 'Gender': 0,
    }

    prediction, status = load_and_predict_heart_disease(test_patient)
    print(f"Status: {status}")
    print(f"Prediction: {prediction}")
