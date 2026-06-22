"""
forecast_model.py — эталонная модель прогнозирования урожайности (ВКР, раздел 3.3).

Назначение
----------
Обучает модель машинного обучения `RandomForestRegressor` (scikit-learn) на наборе
данных, признаки которого соответствуют разделу 3.3.2 пояснительной записки ВКР,
и сохраняет обученный артефакт в `ml/artifacts/demo-model.joblib`. Бэкенд может
загрузить этот артефакт через `ModelArtifactLocator`.

Роль в системе
--------------
Это ЭТАЛОННАЯ (reference) модель — она подтверждает методологию ВКР (Random Forest,
9 признаков, метрики MAE/RMSE/R²). Основной рабочий прогноз в MVP выполняется
прозрачной формулой в бэкенде (`ForecastService`), логика которой совпадает с
функцией генерации целевой переменной ниже (base × weather × agro).

Гиперпараметры (ВКР, раздел 3.3.1):
    n_estimators=100, max_depth=10, min_samples_split=5, random_state=42

Признаки (ВКР, раздел 3.3.2):
    avg_temp, total_precip, avg_humidity, avg_wind, area, soil_type (One-Hot),
    fertilizer_kg_ha, irrigations, prev_yield  →  target: yield (ц/га)

Запуск:
    python ml/training/forecast_model.py
"""

from __future__ import annotations

import argparse
import math
import sys
from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import RandomForestRegressor
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler

RANDOM_STATE = 42

NUMERIC_FEATURES = [
    "avg_temp",        # средняя температура за вегетационный период, °C
    "total_precip",    # суммарные осадки за период, мм
    "avg_humidity",    # средняя влажность воздуха, %
    "avg_wind",        # средняя скорость ветра, м/с
    "area",            # площадь поля, га
    "fertilizer_kg_ha",# внесено удобрений, кг/га
    "irrigations",     # число орошений за сезон
    "prev_yield",      # урожайность за предыдущий сезон, ц/га
]
CATEGORICAL_FEATURES = ["soil_type"]
TARGET = "yield"

SOIL_TYPES = ["чернозём", "суглинок", "супесь", "глина"]
# Поправочный коэффициент плодородия по типу почвы — та же идея, что и в бэкенде.
SOIL_FERTILITY = {"чернозём": 1.10, "суглинок": 1.00, "супесь": 0.90, "глина": 0.92}


def _clamp(value: float, low: float, high: float) -> float:
    return max(low, min(high, value))


def _target_yield(row: pd.Series) -> float:
    """Целевая урожайность как base × weather × agro — совпадает с формулой бэкенда.

    Это «честная» земля истины для синтетики: RandomForest учится восстанавливать
    ту же зависимость, по которой работает прозрачная формула в ForecastService.
    """
    base = row["prev_yield"] * SOIL_FERTILITY[row["soil_type"]]

    # Погодный коэффициент: оптимум осадков ~250 мм, температуры ~18 °C.
    precip_ratio = row["total_precip"] / 250.0
    weather = 1.0 + 0.35 * (_clamp(precip_ratio, 0.5, 1.5) - 1.0)
    weather -= 0.02 * abs(row["avg_temp"] - 18.0)
    weather -= 0.015 * max(0.0, row["avg_wind"] - 5.0)
    weather = _clamp(weather, 0.6, 1.3)

    # Агрокоэффициент: удобрения (норма ~120 кг/га) + орошение.
    fert_ratio = row["fertilizer_kg_ha"] / 120.0
    agro = 1.0 + 0.20 * (_clamp(fert_ratio, 0.0, 1.5) - 1.0)
    agro += 0.03 * min(row["irrigations"], 4)
    agro = _clamp(agro, 0.7, 1.4)

    return base * weather * agro


def generate_dataset(n_samples: int = 400, seed: int = RANDOM_STATE) -> pd.DataFrame:
    """Сгенерировать правдоподобный датасет (если нет реальной выгрузки из БД)."""
    rng = np.random.default_rng(seed)
    df = pd.DataFrame(
        {
            "avg_temp": rng.normal(18.0, 2.5, n_samples).round(1),
            "total_precip": rng.normal(250.0, 60.0, n_samples).clip(80, 450).round(0),
            "avg_humidity": rng.normal(65.0, 8.0, n_samples).clip(35, 95).round(0),
            "avg_wind": rng.normal(4.0, 1.2, n_samples).clip(0.5, 9.0).round(1),
            "area": rng.uniform(40.0, 220.0, n_samples).round(1),
            "fertilizer_kg_ha": rng.normal(120.0, 35.0, n_samples).clip(0, 240).round(0),
            "irrigations": rng.integers(0, 5, n_samples),
            "prev_yield": rng.normal(4.0, 0.6, n_samples).clip(1.5, 6.5).round(2),
            "soil_type": rng.choice(SOIL_TYPES, n_samples),
        }
    )
    noise = rng.normal(0.0, 0.18, n_samples)  # шум измерений ~0.18 ц/га
    df[TARGET] = (df.apply(_target_yield, axis=1) + noise).clip(lower=0.1).round(2)
    return df


def load_dataset(csv_path: Path | None) -> pd.DataFrame:
    """Загрузить датасет из CSV (выгрузка БД) либо сгенерировать синтетику."""
    if csv_path and csv_path.exists():
        print(f"[data] загрузка датасета из {csv_path}")
        return pd.read_csv(csv_path)
    print("[data] CSV не найден — генерируется синтетический датасет")
    return generate_dataset()


def build_pipeline() -> Pipeline:
    """RandomForest c предобработкой: StandardScaler + One-Hot (ВКР 3.3.2)."""
    preprocessor = ColumnTransformer(
        transformers=[
            ("num", StandardScaler(), NUMERIC_FEATURES),
            ("cat", OneHotEncoder(handle_unknown="ignore"), CATEGORICAL_FEATURES),
        ]
    )
    model = RandomForestRegressor(
        n_estimators=100,
        max_depth=10,
        min_samples_split=5,
        random_state=RANDOM_STATE,
    )
    return Pipeline(steps=[("preprocess", preprocessor), ("model", model)])


def train_and_evaluate(df: pd.DataFrame) -> tuple[Pipeline, dict]:
    x = df[NUMERIC_FEATURES + CATEGORICAL_FEATURES]
    y = df[TARGET]

    x_train, x_test, y_train, y_test = train_test_split(
        x, y, test_size=0.2, random_state=RANDOM_STATE
    )

    pipeline = build_pipeline()
    pipeline.fit(x_train, y_train)

    y_pred = pipeline.predict(x_test)
    metrics = {
        "MAE": float(mean_absolute_error(y_test, y_pred)),
        "RMSE": float(math.sqrt(mean_squared_error(y_test, y_pred))),
        "R2": float(r2_score(y_test, y_pred)),
        "n_train": int(len(x_train)),
        "n_test": int(len(x_test)),
    }
    return pipeline, metrics


def main() -> None:
    # Корректный вывод кириллицы и символа R² в консолях Windows (cp1251).
    try:
        sys.stdout.reconfigure(encoding="utf-8")
    except (AttributeError, ValueError):
        pass

    parser = argparse.ArgumentParser(description="Обучение эталонной модели прогноза урожайности (ВКР 3.3)")
    repo_root = Path(__file__).resolve().parents[2]
    parser.add_argument("--data", type=Path, default=repo_root / "ml" / "data" / "training_dataset.csv")
    parser.add_argument("--out", type=Path, default=repo_root / "ml" / "artifacts" / "demo-model.joblib")
    args = parser.parse_args()

    df = load_dataset(args.data)
    print(f"[data] объектов: {len(df)}, признаков: {len(NUMERIC_FEATURES) + len(CATEGORICAL_FEATURES)}")

    pipeline, metrics = train_and_evaluate(df)

    print("\n=== Метрики качества модели (тестовая выборка) ===")
    print(f"  MAE  = {metrics['MAE']:.2f} ц/га")
    print(f"  RMSE = {metrics['RMSE']:.2f} ц/га")
    print(f"  R²   = {metrics['R2']:.2f}")
    print(f"  (train={metrics['n_train']}, test={metrics['n_test']})")

    # joblib импортируется лениво, чтобы метрики печатались даже без записи артефакта.
    import joblib

    args.out.parent.mkdir(parents=True, exist_ok=True)
    joblib.dump(pipeline, args.out)
    print(f"\n[model] артефакт сохранён: {args.out}")


if __name__ == "__main__":
    main()
