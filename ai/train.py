import torch
from torch import nn
from torch.utils.data import DataLoader, random_split
from torchvision import datasets, transforms

torch.manual_seed(42)

transform = transforms.Compose([
    transforms.Grayscale(),
    transforms.Resize((48, 416)),
    transforms.ToTensor(),
])

data = datasets.ImageFolder("dataset", transform=transform)
train_data, val_data, test_data = random_split(data, [1400, 300, 300])
train_loader = DataLoader(train_data, batch_size=32, shuffle=True)


def block(i, o):
    return nn.Sequential(nn.Conv2d(i, o, 3, padding=1), nn.BatchNorm2d(o),
                         nn.ReLU(), nn.MaxPool2d(2))


model = nn.Sequential(
    block(1, 16), block(16, 32), block(32, 64), block(64, 64),
    nn.AdaptiveAvgPool2d((3, 13)), nn.Flatten(),
    nn.Dropout(0.3), nn.Linear(64 * 3 * 13, 2),
)


def accuracy(part):
    model.eval()
    correct = 0
    with torch.no_grad():
        for x, y in DataLoader(part, batch_size=64):
            correct += (model(x).argmax(1) == y).sum().item()
    return 100 * correct / len(part)


optimizer = torch.optim.Adam(model.parameters(), lr=0.001)
loss_fn = nn.CrossEntropyLoss()
best = 0

for epoch in range(15):
    model.train()
    for x, y in train_loader:
        optimizer.zero_grad()
        loss_fn(model(x), y).backward()
        optimizer.step()
    score = accuracy(val_data)
    print(f"Epoch {epoch + 1}: {score:.1f}%")
    if score > best:
        best = score
        torch.save(model.state_dict(), "model.pt")

model.load_state_dict(torch.load("model.pt"))
print(f"Test accuracy: {accuracy(test_data):.1f}%")
print("Classes:", data.classes)