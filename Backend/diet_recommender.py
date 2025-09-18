import os
import base64
import sqlite3

# Constants
DB_PATH = 'food_data/database.db'
IMAGE_FOLDER = 'food_data/food_images/'

# BMI Calculation
def calculate_bmi(weight, height):
    return weight / (height ** 2)

# SQL Query Builder
def build_query(params):
    query = "SELECT title, Image_Name, Cleaned_Ingredients, Instructions FROM food_recipes WHERE 1=1"
    conditions = []

    # Disease filters
    disease_conditions = {
        "Diabetes": '"low no sugar" = 1',
        "Hypertension": '"low sodium" = 1',
        "Celiac Disease": '"wheat gluten free" = 1',
        "Chronic Kidney Disease (CKD)": '"low sodium" = 1',
        "Heart Disease": '"low cholesterol" = 1',
        "Irritable Bowel Syndrome (IBS)": '"quick and healthy" = 1',
        "hypercholesterolemia": '"low cholesterol" = 1'
    }
    for disease, condition in disease_conditions.items():
        if params['conditions'].get(disease, False):
            conditions.append(condition)

    # Force non-alcoholic for certain diseases
    if any(params['conditions'].get(d, False) for d in ['Diabetes', 'Hypertension', 'Heart Disease']):
        params['alcoholic'] = False

    # Allergy filters
    allergy_conditions = {
        "Peanut Allergy": '"peanut free" = 1',
        "Tree Nut Allergy": '"tree nut free" = 1',
        "Milk Allergy": '"dairy free" = 1',
        "Shellfish Allergy": '"shellfish" = 0',
        "Wheat Allergy": '"wheat/gluten-free" = 1',
        "Soy Allergy": '"soy free" = 1'
    }
    for allergy, condition in allergy_conditions.items():
        if params['allergies'].get(allergy, False):
            conditions.append(condition)

    # Vegan
    if params.get('vegan', False):
        conditions.append("isVegan = 1")

    # Alcoholic
    if not params.get('alcoholic', None):
        conditions.append("alcoholic = 0")

    # Drink
    if params.get('drink', None):
        conditions.append("drink = 1")
    else:
        conditions.append("drink = 0")

    # Meal type
    meal = params.get('meal', 'any')
    if meal != 'any':
        conditions.append(f"{meal} = 1")

    # Quick & Easy
    if params.get('quick_and_easy', False):
        conditions.append('"quick and easy" = 1')

    # 3-ingredient recipes
    if params.get('3_ingredient_recipes', False):
        conditions.append('"3-ingredient recipes" = 1')

    # Combine conditions
    if conditions:
        query += " AND " + " AND ".join(conditions)

    return query

# === Image Encoding ===
def get_image_base64(image_name):
    image_path = os.path.join(IMAGE_FOLDER, f"{image_name}.jpg")
    try:
        with open(image_path, "rb") as img_file:
            return base64.b64encode(img_file.read()).decode('utf-8')
    except FileNotFoundError:
        return None

# SQLite Query Execution
def fetch_foods(query):
    with sqlite3.connect(DB_PATH) as conn:
        cursor = conn.cursor()
        cursor.execute(query)
        columns = [desc[0] for desc in cursor.description]
        rows = cursor.fetchall()
        return [dict(zip(columns, row)) for row in rows]