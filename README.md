# Intelligent Document Authentication and Fraud Detection System

Issue and verify certificates using digital signatures, QR codes, OCR and a CNN.

## Features
- JWT login with BCrypt password hashing
- RSA + SHA-256 signed certificates with QR code and PDF download
- Verify, revoke and audit log
- Upload check: OCR text comparison and CNN edit detection

## Tech stack
Java 21, Spring Boot, MySQL, React, Python (PyTorch, FastAPI), Tesseract

## Run
1. Create the `docverify` database in MySQL.
2. Copy `application.properties.example` to `backend/backend/src/main/resources/application.properties` and fill it in.
3. Put `eng.traineddata` in `backend/backend/tessdata`.
4. Run `BackendApplication`.
5. In `ai`: `pip install torch torchvision pillow pymupdf fastapi uvicorn python-multipart`, then `python make_dataset.py`, `python train.py`, `python -m uvicorn service:app --port 8000`
6. In `frontend`: `npm install` and `npm run dev`

## Limitations
The CNN is trained on synthetic data for one certificate template. The private key is stored unencrypted.
