"""Dibuja un informe corporal inventado, con columnas y barras como los de los equipos de gimnasio.

Uso: python3 tools/generate_test_report.py CARPETA
Crea informe-columnas.png (limpio) e informe-columnas-foto.jpg (inclinado, con sombra y ruido).
Todos los datos son ficticios. Necesita Pillow, NumPy y las fuentes Liberation.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

FONTS = "/usr/share/fonts/truetype/liberation/"
W, H = 1640, 2310
page = Image.new("L", (W, H), 255)
draw = ImageDraw.Draw(page)


def text(x, y, value, size=26, bold=False, anchor="lm", fill=0):
    name = "LiberationSans-Bold.ttf" if bold else "LiberationSans-Regular.ttf"
    draw.text((x, y), value, font=ImageFont.truetype(FONTS + name, size), anchor=anchor, fill=fill)


text(80, 90, "INFORME DE PRUEBA", 48, True)
for x, label, value in ((80, "ID", "DEMO-1"), (365, "Altura", "160cm"), (540, "Idade", "40"),
                        (655, "Sexo", "Feminino"), (775, "Data / Hora", "12.03.2026. 10:00")):
    text(x, 183, label, fill=90)
    text(x, 217, value)

text(80, 312, "Análise da Composição Corporal", 34, True, fill=120)
for i, (hint, label, unit, value, limits) in enumerate((
    ("Quantidade total de água no corpo", "Água Corporal Total", "(L)", "35,6", "27,0~33,0"),
    ("Para a construção de músculos", "Proteína", "(kg)", "9,6", "7,2~8,8"),
    ("Para fortalecer os ossos", "Minerais", "(kg)", "3,41", "2,49~3,05"),
    ("Para armazenar energia extra", "Massa de Gordura", "(kg)", "21,8", "10,6~16,9"),
    ("A soma acima", "Peso", "(kg)", "70,4", "45,0~61,0"),
)):
    y = 365 + i * 50
    draw.rectangle((72, y - 24, 710, y + 24), fill=222)
    draw.line((72, y + 25, 1018, y + 25), fill=150)
    text(82, y, hint, 22, fill=90)
    text(470, y, label, 21, True, fill=60)
    text(670, y, unit, 22, fill=60)
    text(825, y, value, 28, anchor="rm")
    text(838, y, "(", 24)
    text(918, y, limits, 24, anchor="mm")
    text(998, y, ")", 24)


def bars(top, rows):
    for i, (label, second, unit, axis, value, end) in enumerate(rows):
        y = top + i * 66
        draw.rectangle((72, y, 262, y + 62), fill=222)
        text(82, y + (18 if second else 31), label, 17, True, fill=60)
        if second:
            text(82, y + 45, second[0], second[1], second[1] > 14, fill=60)
        text(236, y + 31, unit, 22, anchor="mm", fill=60)
        for n, mark in enumerate(axis):
            text(302 + n * 65, y + 20, mark, 18, anchor="mm")
        if unit != "(%)" and "m" not in unit:
            text(995, y + 20, "%", 18, anchor="mm")
        draw.line((264, y + 32, 1005, y + 32), fill=0, width=2)
        draw.rectangle((264, y + 36, end, y + 50), fill=0)
        text(end + 12, y + 50, value, 27)


text(80, 688, "Análise Músculo-Gordura", 34, True, fill=120)
bars(745, (
    ("Peso", None, "(kg)", "55 70 85 100 115 130 145 160 175 190 205".split(), "70,4", 610),
    ("Massa Muscular", ("Esquelética", 17), "(kg)", "70 80 90 100 110 120 130 140 150 160 170".split(), "26,3", 560),
    ("Massa de Gordura", None, "(kg)", "40 60 80 100 160 220 280 340 400 460 520".split(), "21,8", 640),
))
text(80, 1035, "Análise de Obesidade", 34, True, fill=120)
bars(1092, (
    ("IMC", ("Índice de Massa Corporal", 11), "(kg/m²)", "10,0 15,0 18,5 21,0 25,0 30,0 35,0 40,0 45,0 50,0 55,0".split(), "27,5", 590),
    ("PGC", ("Porcentual de Gordura", 13), "(%)", "8,0 13,0 18,0 23,0 28,0 33,0 38,0 43,0 48,0 53,0 58,0".split(), "31,0", 600),
))

for left, title, values in (
    (72, "Análise da Massa Magra Segmentar", ("2,45kg", "95,1%", "2,51kg", "97,3%", "21,3kg", "99,0%", "7,42kg", "98,2%", "7,50kg", "99,4%")),
    (565, "Análise da Gordura Segmentar", ("1,5kg", "151,2%", "1,6kg", "158,3%", "11,2kg", "190,5%", "3,2kg", "130,4%", "3,3kg", "134,8%")),
):
    text(left + 8, 1326, title, 26, True, fill=120)
    draw.rectangle((left, 1350, left + 455, 1815), fill=222)
    draw.ellipse((left + 197, 1385, left + 257, 1445), fill=255)
    draw.rectangle((left + 165, 1450, left + 290, 1640), fill=255)
    draw.rectangle((left + 165, 1640, left + 222, 1790), fill=255)
    draw.rectangle((left + 232, 1640, left + 290, 1790), fill=255)
    for (x, y), kg, percent in zip(((112, 1405), (340, 1405), (222, 1525), (112, 1645), (340, 1645)), values[::2], values[1::2]):
        for dy, value in ((0, kg), (40, percent), (80, "Normal")):
            text(left + x, y + dy, value, 27, anchor="mm")
        for dy in (17, 57):
            draw.line((left + x - 72, y + dy, left + x + 72, y + dy), fill=60)

text(80, 1908, "Histórico da Composição Corporal", 34, True, fill=120)
for i, (label, unit, value) in enumerate((("Peso", "(kg)", "70,4"), ("Massa Muscular", "(kg)", "26,3"), ("PGC", "(%)", "31,0"))):
    y = 1965 + i * 78
    draw.rectangle((72, y - 30, 262, y + 44), fill=222)
    text(82, y, label, 17, True, fill=60)
    text(236, y, unit, 22, anchor="mm", fill=60)
    text(312, y - 4, value, 27, anchor="mm")
    draw.ellipse((306, y + 14, 318, y + 26), fill=0)
    draw.line((264, y + 44, 1018, y + 44), fill=0, width=2)


def heading(y, value):
    text(1070, y, value, 27, True)


heading(332, "Pontuação")
text(1240, 398, "74", 46)
text(1300, 404, "/100 Pontos", 26)
heading(520, "Controle de Peso")
for i, (label, value) in enumerate((("Peso Ideal", "53,8 kg"), ("Controle de Peso", "- 16,6 kg"), ("Controle de Gordura", "- 16,6 kg"), ("Controle Muscular", "0,0 kg"))):
    text(1070, 562 + i * 34, label, 23)
    text(1384, 562 + i * 34, value, 25, anchor="rm")
heading(876, "Relação Cintura-Quadril")
text(1130, 932, "0,88", 27)
text(1405, 904, "0,75", 18, anchor="mm")
text(1465, 904, "0,85", 18, anchor="mm")
heading(985, "Nível de Gordura Visceral")
text(1130, 1047, "Nível", 23)
text(1210, 1047, "9", 27)
text(1435, 1019, "10", 24, anchor="mm")
heading(1093, "Dados adicionais")
for i, (label, value, unit, limits) in enumerate((
    ("Massa Livre de Gordura", "48,6", "kg", "36,7~44,9"), ("Taxa Metabólica Basal", "1420", "kcal", "1466~1702"),
    ("Grau de Obesidade", "131", "%", "90~110"), ("SMI", "6,6", "kg/m²", None),
    ("Ingestão calórica recomendada", "1836", "kcal", None),
)):
    y = 1129 + i * 38
    text(1070, y, label, 20 if len(label) < 25 else 15)
    text(1352, y, value, 26, anchor="rm")
    text(1360, y, unit, 20, True)
    if limits:
        text(1412, y, "(", 22)
        text(1486, y, limits, 21, anchor="mm")
        text(1552, y, ")", 22)
heading(1333, "Perdas de calorias do exercício")
for i, (a, b, c, d) in enumerate((("Golfe", "124", "Ioga", "141"), ("Caminhada", "141", "Tênis de mesa", "159"), ("Boxe", "211", "Ciclismo", "211"))):
    y = 1374 + i * 36
    text(1074, y, a, 24)
    text(1304, y, b, 26, anchor="rm")
    text(1320, y, c, 24)
    text(1554, y, d, 26, anchor="rm")

out = Path(sys.argv[1])
page.save(out / "informe-columnas.png")

# Aspecto de foto: hoja sobre una mesa, algo inclinada, con sombra, desenfoque y ruido.
scale = 0.87
sheet = page.resize((int(W * scale), int(H * scale)), Image.LANCZOS)
photo = Image.new("L", (1500, 2060), 95)
photo.paste(sheet, (36, 25))
photo = photo.transform(photo.size, Image.PERSPECTIVE, (1.0, 0.012, -14, -0.014, 1.0, 12, 0.000004, 0.000006), Image.BICUBIC)
pixels = np.asarray(photo.filter(ImageFilter.GaussianBlur(0.6)), dtype=float)
rows, columns = np.mgrid[0:pixels.shape[0], 0:pixels.shape[1]]
light = 0.97 - 0.42 * (columns / pixels.shape[1]) * (rows / pixels.shape[0])
noise = np.random.default_rng(7).normal(0, 5, pixels.shape)
Image.fromarray(np.clip(pixels * light + noise, 0, 255).astype("uint8")).save(out / "informe-columnas-foto.jpg", quality=85)
