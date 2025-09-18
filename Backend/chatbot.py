# --- Imports ---
import os
import re
import torch
import tarfile
from transformers import (
    AutoTokenizer,
    AutoModelForCausalLM,
    AutoModelForSequenceClassification
)

# --- Emotion Labels ---
GO_EMOTION_NAMES_FOR_CHATBOT = [
    'admiration', 'amusement', 'anger', 'annoyance', 'approval',
    'caring', 'confusion', 'curiosity', 'desire', 'disappointment',
    'disapproval', 'disgust', 'embarrassment', 'excitement', 'fear',
    'gratitude', 'grief', 'joy', 'love', 'nervousness', 'optimism',
    'pride', 'realization', 'relief', 'remorse', 'sadness', 'surprise',
    'neutral'
]

# Create a mapping from index to label name
ID_TO_LABEL_FOR_CHATBOT = {
    i: name for i, name in enumerate(GO_EMOTION_NAMES_FOR_CHATBOT)
}

# --- Global Model and Tokenizer Paths ---
CHATBOT_MODEL_DIR = "chatbot_model"
EMOTION_CLASSIFIER_MODEL_PATH = "emotion_classifier_model"

# --- Special Tokens and Parameters ---
speaker1_token = "<speaker1_token>"
speaker2_token = "<speaker2_token>"
casual_chat_mode_token = "<casual_chat_mode>"
therapy_mode_token = "<therapy_mode>"
MAX_LENGTH = 256
THERAPY_TRIGGER_EMOTIONS = [
    "sadness", "anger", "disgust", "fear", "grief", "remorse",
    "annoyance", "disappointment", "nervousness", "confusion"
]

# --- Load Models and Tokenizers (One-time) ---
print("--- Loading Chatbot and Emotion Classifier Models ---")

# Load fine-tuned chatbot model
try:
    fine_tuned_tokenizer = AutoTokenizer.from_pretrained(CHATBOT_MODEL_DIR)
    fine_tuned_model = AutoModelForCausalLM.from_pretrained(CHATBOT_MODEL_DIR)
    fine_tuned_model.eval()
    print(f"Chatbot model and tokenizer loaded from {CHATBOT_MODEL_DIR}")
except Exception as e:
    print(f"Error loading chatbot model: {e}")
    fine_tuned_tokenizer = None
    fine_tuned_model = None

# Extract and load emotion classifier
try:
    if not os.path.exists(EMOTION_CLASSIFIER_MODEL_PATH):
        print("Extracting emotion classifier...")
        file_path = '/content/drive/MyDrive/emotion-classifier-pytorch-default-v1.tar.gz'
        with tarfile.open(file_path, 'r:gz') as tar:
            tar.extractall(path=EMOTION_CLASSIFIER_MODEL_PATH)
        print("Extraction complete.")

    emotion_classifier_tokenizer = AutoTokenizer.from_pretrained(EMOTION_CLASSIFIER_MODEL_PATH)
    emotion_classifier_model = AutoModelForSequenceClassification.from_pretrained(EMOTION_CLASSIFIER_MODEL_PATH)
    emotion_classifier_model.eval()
    print("Emotion classifier loaded successfully.")

except Exception as e:
    print(f"Error loading emotion classifier: {e}")
    emotion_classifier_tokenizer = None
    emotion_classifier_model = None


# --- Helper Functions ---
def predict_emotion_with_classifier(text):
    """Predicts the emotion using the loaded classifier."""
    if emotion_classifier_model is None or not ID_TO_LABEL_FOR_CHATBOT:
        print("Warning: Emotion classifier not available. Using fallback.")
        return "no emotion", 0.0

    inputs = emotion_classifier_tokenizer(
        text,
        truncation=True,
        padding=True,
        max_length=128,
        return_tensors="pt"
    )
    inputs = {k: v.to(emotion_classifier_model.device) for k, v in inputs.items()}

    with torch.no_grad():
        outputs = emotion_classifier_model(**inputs)

    logits = outputs.logits
    predictions = torch.argmax(logits, dim=-1)
    predicted_label_id = predictions.item()
    predicted_label = ID_TO_LABEL_FOR_CHATBOT.get(predicted_label_id, "unknown")

    probabilities = torch.softmax(logits, dim=-1)[0]
    confidence = probabilities[predicted_label_id].item()

    return predicted_label, confidence


def determine_mode(user_input, current_mode):
    """
    Determines if the conversation should be in therapy mode based on predicted emotion.
    """
    predicted_emotion, confidence = predict_emotion_with_classifier(user_input)
    print(f" [DEBUG] User emotion detected: '{predicted_emotion}' (Confidence: {confidence:.2f})")

    if predicted_emotion in THERAPY_TRIGGER_EMOTIONS and confidence > 0.5:
        return therapy_mode_token

    if current_mode == therapy_mode_token:
        if predicted_emotion in ["no emotion", "happiness", "joy", "amusement", "optimism", "gratitude",
                                 "pride", "relief"] and confidence > 0.8:
            return casual_chat_mode_token
        return therapy_mode_token

    return casual_chat_mode_token


def generate_hybrid_response(user_input, chat_history, current_mode):

    # Check if models are loaded
    if fine_tuned_model is None or fine_tuned_tokenizer is None:
        return "Sorry, the chatbot models are not available at the moment.", chat_history, current_mode

    # Determine mode for this turn
    new_determined_mode = determine_mode(user_input, current_mode)
    new_mode = new_determined_mode
    print(f" [DEBUG] Current conversation mode: {new_mode}")

    # Add user's current input to history
    new_history = chat_history + [(speaker1_token, user_input.strip())]

    # Construct the full prompt from history based on the current mode
    history_string = " ".join([f"{speaker} {text}" for speaker, text in new_history])
    temp_input_ids = fine_tuned_tokenizer.encode(history_string, add_special_tokens=False, truncation=True,
                                                 max_length=MAX_LENGTH - 2)
    input_prompt_for_model = fine_tuned_tokenizer.decode(temp_input_ids, skip_special_tokens=True)
    input_prompt_for_model = f"{new_mode} {input_prompt_for_model} {speaker2_token}"

    inputs = fine_tuned_tokenizer.encode_plus(
        input_prompt_for_model,
        return_tensors="pt",
        return_attention_mask=True,
        max_length=MAX_LENGTH,
        truncation=True,
        padding="max_length"
    )
    input_ids = inputs["input_ids"]
    attention_mask = inputs["attention_mask"]

    # Define stopping criteria
    stop_token_ids = [
        fine_tuned_tokenizer.eos_token_id,
        fine_tuned_tokenizer.convert_tokens_to_ids(speaker1_token),
        fine_tuned_tokenizer.convert_tokens_to_ids(casual_chat_mode_token),
        fine_tuned_tokenizer.convert_tokens_to_ids(therapy_mode_token)
    ]

    # Generate text
    output = fine_tuned_model.generate(
        input_ids,
        attention_mask=attention_mask,
        max_new_tokens=50,
        num_return_sequences=1,
        pad_token_id=fine_tuned_tokenizer.pad_token_id,
        eos_token_id=stop_token_ids,
        do_sample=True,
        top_k=50,
        top_p=0.95,
        temperature=0.7,
        no_repeat_ngram_size=3,
    )

    generated_tokens = output[0][input_ids.shape[-1]:]
    generated_text = fine_tuned_tokenizer.decode(generated_tokens, skip_special_tokens=True)

    # Clean up
    generated_text = re.sub(
        r'|'.join(map(re.escape, [speaker1_token, speaker2_token, casual_chat_mode_token, therapy_mode_token])), '',
        generated_text).strip()
    match = re.search(
        r'|'.join(map(re.escape, [speaker1_token, speaker2_token, casual_chat_mode_token, therapy_mode_token])),
        generated_text)
    if match:
        generated_text = generated_text[:match.start()].strip()

    # Add chatbot's response to history
    new_history.append((speaker2_token, generated_text))

    return generated_text, new_history, new_mode
