from flask import Flask, request, jsonify
from flask_cors import CORS

import chatbot
import predict_ultrasound
import predict_diabetes
import predict_heart_disease
import predict_skin_disease
import generate_response
from diet_recommender import calculate_bmi, build_query, get_image_base64, fetch_foods
import os
import random

app = Flask(__name__)
CORS(app)  # Enable CORS for all routes


@app.route('/predict_ultrasound', methods=['POST'])
def predict_ultrasound_endpoint():
    """Endpoint for ultrasound image classification."""
    if 'file' not in request.files:
        return jsonify({'error': 'No file part in the request'}), 400

    file = request.files['file']

    if file.filename == '':
        return jsonify({'error': 'No selected file'}), 400

    if file:
        img_data = file.read()
        prediction_result, status_code = predict_ultrasound.load_models_and_predict(img_data)

        return jsonify(prediction_result), status_code

    return jsonify({'error': 'An unexpected error occurred'}), 500


@app.route('/predict_diabetes', methods=['POST'])
def predict_diabetes_endpoint():
    """Endpoint for diabetes risk prediction."""
    try:
        # Get the JSON data from the request body
        data = request.get_json(force=True)

        # Check if the data is valid
        if not data:
            return jsonify({'error': 'No JSON data provided in the request body.'}), 400

        # Call the diabetes prediction function
        prediction_result, status_code = predict_diabetes.load_and_predict_diabetes(data)

        return jsonify(prediction_result), status_code

    except Exception as e:
        return jsonify({'error': f'An error occurred: {str(e)}'}), 500


@app.route('/predict_heart_disease', methods=['POST'])
def predict_heart_disease_endpoint():
    """Endpoint for heart disease risk prediction."""
    try:
        data = request.get_json(force=True)
        if not data:
            return jsonify({'error': 'No JSON data provided in the request body.'}), 400

        # Call the new heart disease prediction function
        prediction_result, status_code = predict_heart_disease.load_and_predict_heart_disease(data)

        return jsonify(prediction_result), status_code

    except Exception as e:
        return jsonify({'error': f'An unexpected error occurred: {str(e)}'}), 500


@app.route('/predict_skin_disease', methods=['POST'])
def predict_skin_disease_endpoint():
    """Endpoint for skin disease classification."""
    if 'file' not in request.files:
        return jsonify({'error': 'No file part in the request'}), 400

    file = request.files['file']

    if file.filename == '':
        return jsonify({'error': 'No selected file'}), 400

    if file:
        img_data = file.read()
        prediction_result, status_code = predict_skin_disease.load_and_predict_skin_disease(img_data)

        return jsonify(prediction_result), status_code

    return jsonify({'error': 'An unexpected error occurred'}), 500


@app.route('/food_recommend', methods=['POST'])
def recommend_food():
    data = request.json

    # Extract user inputs
    gender = data.get('gender')
    height = data.get('height')
    weight = data.get('weight')
    conditions = data.get('conditions', {})
    allergies = data.get('allergies', {})
    vegan = data.get('vegan', False)
    alcoholic = data.get('alcoholic', None)
    drink = data.get('drink', None)
    meal = data.get('meal', 'any')
    quick_and_easy = data.get('quick_and_easy', False)
    three_ingredient_recipes = data.get('3_ingredient_recipes', False)

    # Calculate BMI
    bmi = calculate_bmi(weight, height)
    print(f"BMI calculated: {bmi:.2f}")

    # Build query
    params = {
        'conditions': conditions,
        'allergies': allergies,
        'vegan': vegan,
        'alcoholic': alcoholic,
        'drink': drink,
        'meal': meal,
        'quick and easy': quick_and_easy,
        '3-ingredient recipes': three_ingredient_recipes
    }
    query = build_query(params)
    print(f"Query: {query}")

    # Fetch results
    foods = fetch_foods(query)

    # Limit to 10 random results
    if len(foods) > 10:
        foods = random.sample(foods, 10)

    # Attach base64 images
    for food in foods:
        image_name = food.get('Image_Name')
        food['image'] = get_image_base64(image_name)
        food.pop('Image_Name', None)

    return jsonify({"food": foods})


@app.route('/chat', methods=['POST'])
def gemini_chat_endpoint():

    try:
        data = request.get_json()
        user_message = data.get('message')
        session_id = data.get('session_id')

        if not user_message or not session_id:
            return jsonify({'error': 'Invalid input. "message" and "session_id" are required.'}), 400

        response_text = generate_response.generate_gemini_response(user_message, session_id)

        # Return the response
        return jsonify({
            'response': response_text,
            'history': generate_response.chat_history.get(session_id)
        }), 200

    except Exception as e:
        return jsonify({'error': f'An unexpected error occurred: {str(e)}'}), 500



if __name__ == '__main__':
    if not os.path.exists('breast_cancer_model'):
        print("Warning: 'breast_cancer_model' directory for ultrasound model not found.")
    if not os.path.exists('diabetes_risk_model'):
        print("Warning: 'diabetes_risk_model' directory not found.")
    if not os.path.exists('heart_disease_risk_model'):
        print("Warning: 'heart_disease_risk_model' directory not found.")
    if not os.path.exists('skin_disease_model'):
        print("Warning: 'skin_disease_model' directory not found.")

    app.run(host='0.0.0.0', port=5000, debug=True)

