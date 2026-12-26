import sys

import pymupdf
import torch
from PIL import Image
from torch import nn
from torchvision import transforms

ZOOM = 200 / 72


def block(i, o):
    return nn.Sequential(nn.Conv2d(i, o, 3, padding=1), nn.BatchNorm2d(o),
                         nn.ReLU(), nn.MaxPool2d(2))


model = nn.Sequential(
    block(1, 16), block(16, 32), block(32, 64), block(64, 64),
    nn.AdaptiveAvgPool2d((3, 13)), nn.Flatten(),
    nn.Dropout(0.3), nn.Linear(64 * 3 * 13, 2),
)
model.load_state_dict(torch.load("model.pt"))
model.eval()

transform = transforms.Compose([
    transforms.Grayscale(),
    transforms.Resize((48, 416)),
    transforms.ToTensor(),
])

path = sys.argv[1]
if path.lower().endswith(".pdf"):
    pix = pymupdf.open(path)[0].get_pixmap(matrix=pymupdf.Matrix(ZOOM, ZOOM))
    page = Image.frombytes("RGB", (pix.width, pix.height), pix.samples)
    page.save("page.png")
else:
    page = Image.open(path).convert("RGB")

for label, base in [("Name", 192), ("Course", 222), ("Grade", 252), ("Issue Date", 282)]:
    box = [round(v * ZOOM) for v in (70, base - 22, 370, base + 10)]
    x = transform(page.crop(box)).unsqueeze(0)
    with torch.no_grad():
        score = model(x).softmax(1)[0, 1].item()
    print(f"{label}: {'TAMPERED' if score > 0.5 else 'genuine'} ({score:.2f})")