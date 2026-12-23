import json
import os
import matplotlib.pyplot as plt

dossier = os.path.dirname(os.path.abspath(__file__))
with open(os.path.join(dossier, "mesures.json"), encoding="utf-8") as f:
    mesures = json.load(f)

threads = [2, 4, 6, 8, 10, 12, 20, 30]
plt.rcParams["font.family"] = "serif"


def tracer_machine(cfg):
    nom = cfg["nom"]
    t_seq = cfg["temps_sequentiel_s"]
    t_par = cfg["temps_paralleles_s"]
    accelerations = [t_seq / t_par[str(p)] for p in threads]

    print(f"\n=== {nom} (T_seq = {t_seq:.1f} s) ===")
    print("Threads | Temps (s) | Accélération")
    for p, s_mes in zip(threads, accelerations):
        print(f"{p:>7d} | {t_par[str(p)]:>9.1f} | {s_mes:>12.1f}")

    # Loi d'Amdahl estimée uniquement sur p = 2 et p = 4
    s2 = (1 / accelerations[0] - 1 / 2) / (1 - 1 / 2)
    s4 = (1 / accelerations[1] - 1 / 4) / (1 - 1 / 4)
    s = (s2 + s4) / 2
    print(f"Amdahl (p=2, p=4) : s_2 = {s2:.4f}, s_4 = {s4:.4f}, s = {s:.4f}")
    if s > 0:
        print(f"Accélération limite théorique (1 / s) : {1 / s:.2f}")

    plt.figure(figsize=(7.2, 4.1), dpi=300)
    plt.plot(threads, accelerations, "ko-", linewidth=1.6, markersize=5, label="Accélération mesurée")

    if s > 0:
        x_amdahl = [2 + i * 0.25 for i in range(113)]
        y_amdahl = [1 / (s + (1 - s) / x) for x in x_amdahl]
        s_fr = f"{s:.3f}".replace(".", ",")
        plt.plot(x_amdahl, y_amdahl, "--", color="#555555", linewidth=1.3, label=f"Loi d'Amdahl (s = {s_fr})")

    if cfg.get("p_cores"):
        plt.axvline(cfg["p_cores"], color="#666666", linestyle="--", linewidth=0.9, label=f"P-cores ({cfg['p_cores']})")
    if cfg.get("coeurs_physiques"):
        plt.axvline(cfg["coeurs_physiques"], color="#333333", linestyle=":", linewidth=1.1, label=f"Cœurs physiques ({cfg['coeurs_physiques']})")
    if cfg.get("coeurs_logiques") and cfg["coeurs_logiques"] != cfg.get("coeurs_physiques"):
        plt.axvline(cfg["coeurs_logiques"], color="#888888", linestyle="-.", linewidth=1.0, label=f"Cœurs logiques ({cfg['coeurs_logiques']})")

    plt.xlabel("Nombre de threads (p)")
    plt.ylabel("Accélération de parallélisme (S)")
    plt.title(f"Accélération en fonction du nombre de threads - {nom}", fontsize=11)
    plt.xticks(threads)
    plt.xlim(1, 31)
    plt.ylim(bottom=0)
    plt.grid(True, linestyle=":", linewidth=0.5, color="#BDBDBD")
    plt.legend(facecolor="white", edgecolor="black", fontsize=9)
    plt.tight_layout()

    sortie = os.path.join(dossier, cfg["fichier_sortie"])
    plt.savefig(sortie, dpi=300)
    plt.close()
    print(f"Courbe enregistrée : {sortie}")


for cle in ("machine_principale", "machine_complementaire"):
    tracer_machine(mesures[cle])
