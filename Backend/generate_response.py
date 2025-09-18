# --- Imports ---
import os
import json
import requests
import time

# --- Gemini API Configuration ---
# Your Gemini API Key should be set as an environment variable
# If not set, the code will default to an empty string.
GEMINI_API_KEY = "AIzaSyAHdKMlNpEOcmnl34ZyyC4upKn7xQ6D94k"
GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-05-20:generateContent"

# --- In-memory Chat History (for demonstration) ---
# This dictionary stores chat history for different sessions.
# In a production environment, you would use a persistent database like Redis or Firestore.
chat_history = {}


# --- Helper Functions ---
def _get_user_chat_history(session_id):
    """
    Retrieves or initializes the chat history for a given session ID.
    This is an internal helper function for this file.
    """
    if session_id not in chat_history:
        # Start with a system prompt to define the chatbot's persona.
        # This prompt is crucial for setting the tone of the conversation.
        system_prompt = {
            "role": "user",
            "parts": [
                {
                    "text": (
                        "You are a compassionate, empathetic, and non-judgmental chatbot. "
                        "Your purpose is to offer a safe space for users to express their feelings "
                        "and to provide supportive, helpful responses. "
                        "When a user expresses a negative emotion like sadness, anxiety, or stress, "
                        "acknowledge their feelings, validate their experience, and respond with empathy. "
                        "Keep your responses concise but warm and encouraging. "
                        "Always maintain a positive and supportive tone. "
                        "Avoid giving direct medical advice, as you are not a licensed professional. "
                        "Instead, offer comforting words, gentle prompts to encourage further sharing, "
                        "and general suggestions for well-being such as practicing mindfulness or seeking professional help. "
                        "Never use emojis or exclamation points, as they can sometimes trivialize sensitive topics."
                    )
                }
            ]
        }
        chat_history[session_id] = [system_prompt]
    return chat_history[session_id]


def generate_gemini_response(user_input, session_id):

    user_chat_history = _get_user_chat_history(session_id)

    # Add the user's new message to the history for the API call.
    api_chat_history = user_chat_history + [{"role": "user", "parts": [{"text": user_input}]}]

    payload = {
        "contents": api_chat_history,
        "generationConfig": {
            "temperature": 0.7
        },
    }

    try:
        # Implement exponential backoff to handle potential API rate-limiting.
        retries = 3
        for i in range(retries):
            response = requests.post(
                f"{GEMINI_API_URL}?key={GEMINI_API_KEY}",
                json=payload
            )
            if response.status_code == 429 and i < retries - 1:
                delay = 2 ** i
                print(f"Rate limited. Retrying in {delay} seconds...")
                time.sleep(delay)
                continue
            response.raise_for_status()  # Raise an exception for other bad status codes.
            break
        else:
            return "I'm sorry, I am unable to connect to the service right now. Please try again later."

        result = response.json()

        # Robustly parse the response to prevent errors if the structure is unexpected.
        generated_text = "Sorry, I couldn't generate a response. Please try again."
        candidates = result.get('candidates')
        if candidates and candidates[0].get('content'):
            content = candidates[0]['content']
            if content.get('parts'):
                parts = content['parts']
                if parts and parts[0].get('text'):
                    generated_text = parts[0]['text']

        # Add the model's response to the in-memory chat history.
        user_chat_history.append({"role": "model", "parts": [{"text": generated_text}]})

        return generated_text

    except requests.exceptions.RequestException as e:
        print(f"Error calling Gemini API: {e}")
        return "I'm having trouble connecting right now. Please try again later."
    except json.JSONDecodeError as e:
        print(f"Error parsing Gemini API response: {e}")
        return "There was an issue processing the response. Please try again."
