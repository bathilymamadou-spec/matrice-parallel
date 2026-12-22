#!/usr/bin/env python3
"""Calcule les accélérations, calibre la loi d'Amdahl (p = 2 et 4) et trace la Figure 1."""

import argparse
import json
import os
from pathlib import Path
import sys

os.environ.setdefault("MPLCONFIGDIR", "/tmp/mpl_cache")

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

THREADS_ATTENDUS = [2, 4, 6, 8, 10, 12, 20, 30]
BASE_DIR = Path(__file__).resolve().parent
DEFAULT_INPUT = BASE_DIR / "mesures.json"
DEFAULT_OUTPUT = BASE_DIR / "courbe_acceleration.png"


def charger_mesures(chemin: Path) -> dict:
    with chemin.open("r", encoding="utf-8") as f:
        return json.load(f)


def valider_mesures(data: dict) -> tuple[float, dict[int, float]]:
    t_seq = data.get("temps_sequentiel_s")
    t_par_raw = data.get("temps_paralleles_s", {})
    manquants = []
    if t_seq is None:
        manquants.append("temps_sequentiel_s")
    t_par: dict[int, float] = {}
    for p in THREADS_ATTENDUS:
        val = t_par_raw.get(str(p))
        if val is None:
            manquants.append(f"temps_paralleles_s[{p}]")
        else:
            t_par[p] = float(val)
    if manquants:
        raise ValueError(
            "Mesures incomplètes dans mesures.json. Champs manquants : "
            + ", ".join(manquants)
        )
    return float(t_seq), t_par


def estimer_amdahl(accelerations: dict[int, float]) -> tuple[float, float, float]:
    s2 = (1.0 / accelerations[2] - 1.0 / 2.0) / (1.0 - 1.0 / 2.0)
    s4 = (1.0 / accelerations[4] - 1.0 / 4.0) / (1.0 - 1.0 / 4.0)
    s_moy = 0.5 * (s2 + s4)
    return s2, s4, s_moy


def amdahl(p: float, s: float) -> float:
    return 1.0 / (s + (1.0 - s) / p)


def tracer_courbe(data: dict, sortie: Path) -> None:
    t_seq, t_par = valider_mesures(data)
    acc = {p: t_seq / t_par[p] for p in THREADS_ATTENDUS}
    s2, s4, s_moy = estimer_amdahl(acc)

    print("=== Résultats (arrondis à 1 chiffre après la virgule) ===")
    print(f"Temps séquentiel : {t_seq:.1f} s")
    print("Threads | Temps (s) | Accélération")
    for p in THREADS_ATTENDUS:
        print(f"{p:>7d} | {t_par[p]:>9.1f} | {acc[p]:>12.1f}")
    print(f"\nAmdahl (p=2 et p=4) : s_2 = {s2:.4f}, s_4 = {s4:.4f}, s = {s_moy:.4f}")
    if s_moy > 0:
        print(f"Accélération limite théorique (1 / s) : {1.0 / s_moy:.2f}")
    else:
        print("Attention : s <= 0 (accélération super-linéaire ou bruit de mesure), courbe d'Amdahl non tracée.")

    plt.rcParams["font.family"] = "serif"
    plt.rcParams["font.serif"] = ["Times New Roman", "Liberation Serif", "DejaVu Serif"]
    plt.rcParams["axes.edgecolor"] = "#000000"
    plt.rcParams["axes.linewidth"] = 0.8

    fig, ax = plt.subplots(figsize=(7.2, 4.2), dpi=300)
    xs = THREADS_ATTENDUS
    ys = [acc[p] for p in xs]

    ax.plot(xs, ys, color="#000000", linewidth=1.6, marker="o", markersize=5, label="Accélération mesurée")

    if s_moy > 0:
        x_dense = [2 + i * 0.25 for i in range(int((30 - 2) / 0.25) + 1)]
        y_amdahl = [amdahl(x, s_moy) for x in x_dense]
        ax.plot(
            x_dense,
            y_amdahl,
            color="#555555",
            linewidth=1.3,
            linestyle="--",
            label=f"Loi d'Amdahl (s = {s_moy:.3f})",
        )

    machine = data.get("machine", {})
    c_phys = machine.get("coeurs_physiques")
    c_log = machine.get("coeurs_logiques")
    if isinstance(c_phys, int) and 2 <= c_phys <= 30:
        ax.axvline(c_phys, color="#444444", linestyle=":", linewidth=1.0, label=f"Cœurs physiques ({c_phys})")
    if isinstance(c_log, int) and 2 <= c_log <= 30 and c_log != c_phys:
        ax.axvline(c_log, color="#888888", linestyle="-.", linewidth=1.0, label=f"Cœurs logiques ({c_log})")

    ax.set_xlabel("Nombre de threads (p)", fontsize=10.5)
    ax.set_ylabel("Accélération de parallélisme (S)", fontsize=10.5)
    ax.set_title("Accélération en fonction du nombre de threads (M = 4096, N = 2048, P = 2048)", fontsize=11)
    ax.set_xticks(THREADS_ATTENDUS)
    ax.set_xlim(1, 31)
    ax.set_ylim(bottom=0)
    ax.grid(True, linestyle=":", linewidth=0.5, color="#BDBDBD")
    ax.legend(frameon=True, facecolor="#FFFFFF", edgecolor="#000000", fontsize=9)

    fig.tight_layout()
    sortie.parent.mkdir(parents=True, exist_ok=True)
    fig.savefig(sortie, dpi=300)
    plt.close(fig)
    print(f"Courbe enregistrée : {sortie}")


def main() -> int:
    parser = argparse.ArgumentParser(description="Génère la courbe d'accélération du produit matriciel.")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT, help="Fichier JSON des mesures.")
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT, help="Image PNG de sortie.")
    parser.add_argument(
        "--self-test",
        type=Path,
        default=None,
        help="Exécute un test de rendu sur des données synthétiques en mémoire vers le PNG indiqué.",
    )
    args = parser.parse_args()

    if args.self_test is not None:
        demo = {
            "machine": {"coeurs_physiques": 4, "coeurs_logiques": 8},
            "temps_sequentiel_s": 40.0,
            "temps_paralleles_s": {
                "2": 21.5, "4": 11.8, "6": 9.8, "8": 9.0,
                "10": 9.2, "12": 9.5, "20": 10.1, "30": 10.6,
            },
        }
        tracer_courbe(demo, args.self_test)
        return 0

    try:
        data = charger_mesures(args.input)
        tracer_courbe(data, args.output)
    except (FileNotFoundError, ValueError) as exc:
        print(f"[INFO] {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
