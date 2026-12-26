import io
import random
from pathlib import Path

import pymupdf
from PIL import Image, ImageDraw, ImageFont

ZOOM = 200 / 72
FONTS = ["arialbd.ttf", "arial.ttf", "calibrib.ttf", "segoeuib.ttf", "timesbd.ttf"]
NAMES = ["Priya", "Arun", "Kavin", "Divya", "Rahul", "Sneha", "Vijay", "Meena"]
COURSES = ["B.E CSE", "B.E ECE", "B.Tech IT", "B.E EEE", "B.E MECH", "MCA"]
GRADES = ["O", "A+", "A", "B+", "B", "C"]


def random_value(label):
    if label == "Name: ":
        return random.choice(NAMES)
    if label == "Course: ":
        return random.choice(COURSES)
    if label == "Grade: ":
        return random.choice(GRADES)
    return f"20{random.randint(20, 26)}-{random.randint(1, 12):02}-{random.randint(1, 28):02}"


def render(text):
    doc = pymupdf.open()
    page = doc.new_page(width=300, height=32)
    page.insert_text((10, 22), text, fontname="hebo", fontsize=14)
    pix = page.get_pixmap(matrix=pymupdf.Matrix(ZOOM, ZOOM))
    return Image.frombytes("RGB", (pix.width, pix.height), pix.samples)


def tamper(img, label):
    x = (10 + pymupdf.get_text_length(label, fontname="hebo", fontsize=14)) * ZOOM
    draw = ImageDraw.Draw(img)
    draw.rectangle([x, 0, img.width, img.height], fill="white")
    size = round(14 * ZOOM * random.uniform(0.85, 1.15))
    font = ImageFont.truetype(random.choice(FONTS), size)
    gray = random.randint(0, 50)
    position = (x + random.randint(-4, 8), 22 * ZOOM + random.randint(-5, 5))
    draw.text(position, random_value(label), font=font, fill=(gray,) * 3, anchor="ls")
    return img


def degrade(img):
    scale = random.uniform(0.6, 1.0)
    small = img.resize((int(img.width * scale), int(img.height * scale)))
    buffer = io.BytesIO()
    small.resize(img.size).save(buffer, "JPEG", quality=random.randint(60, 95))
    return Image.open(buffer)


for kind in ["genuine", "tampered"]:
    folder = Path("dataset") / kind
    folder.mkdir(parents=True, exist_ok=True)
    for i in range(1000):
        label = random.choice(["Name: ", "Course: ", "Grade: ", "Issue Date: "])
        img = render(label + random_value(label))
        if kind == "tampered":
            img = tamper(img, label)
        degrade(img).save(folder / f"{i}.png")
    print(kind, "done")