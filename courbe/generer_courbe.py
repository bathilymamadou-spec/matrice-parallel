import json
import os
import matplotlib.pyplot as plt

# Lecture des mesures
dossier = os.path.dirname(os.path.abspath(__file__))
with open(os.path.join(dossier, "mesures.json"), encoding="utf-8") as f:
    data = json.load(f)

threads = [2, 4, 6, 8, 10, 12, 20, 30]
t_seq = data["temps_sequentiel_s"]
t_par = data["temps_paralleles_s"]

if t_seq is None or any(t_par[str(p)] is None for p in threads):
    print("Compléter mesures.json avant de lancer le script.")
    raise SystemExit(1)

# Calcul des accélérations (S = T_seq / T_par)
accelerations = [t_seq / t_par[str(p)] for p in threads]

print(f"Temps séquentiel : {t_seq:.1f} s")
print("Threads | Temps (s) | Accélération")
for p, s_mes in zip(threads, accelerations):
    print(f"{p:>7d} | {t_par[str(p)]:>9.1f} | {s_mes:>12.1f}")

# Estimation de la fraction séquentielle s (loi d'Amdahl sur p = 2 et p = 4)
s2 = (1 / accelerations[0] - 1 / 2) / (1 - 1 / 2)
s4 = (1 / accelerations[1] - 1 / 4) / (1 - 1 / 4)
s = (s2 + s4) / 2
print(f"\nAmdahl : s_2 = {s2:.4f}, s_4 = {s4:.4f}, s = {s:.4f}")
if s > 0:
    print(f"Accélération maximale théorique (1 / s) : {1 / s:.2f}")

# Tracé de la courbe (style sobre noir et blanc, 300 DPI)
plt.rcParams["font.family"] = "serif"
plt.figure(figsize=(7.2, 4.2), dpi=300)

plt.plot(threads, accelerations, "ko-", linewidth=1.6, markersize=5, label="Accélération mesurée")

if s > 0:
    x_amdahl = [2 + i * 0.25 for i in range(113)]
    y_amdahl = [1 / (s + (1 - s) / x) for x in x_amdahl]
    plt.plot(x_amdahl, y_amdahl, "--", color="#555555", linewidth=1.3, label=f"Loi d'Amdahl (s = {s:.3f})")

c_phys = data["machine"]["coeurs_physiques"]
c_log = data["machine"]["coeurs_logiques"]
if c_phys:
    plt.axvline(c_phys, color="#444444", linestyle=":", linewidth=1.0, label=f"Cœurs physiques ({c_phys})")
if c_log and c_log != c_phys:
    plt.axvline(c_log, color="#888888", linestyle="-.", linewidth=1.0, label=f"Cœurs logiques ({c_log})")

plt.xlabel("Nombre de threads (p)")
plt.ylabel("Accélération de parallélisme (S)")
plt.title("Accélération en fonction du nombre de threads (M = 4096, N = 2048, P = 2048)", fontsize=11)
plt.xticks(threads)
plt.xlim(1, 31)
plt.ylim(bottom=0)
plt.grid(True, linestyle=":", linewidth=0.5, color="#BDBDBD")
plt.legend(facecolor="white", edgecolor="black")
plt.tight_layout()

sortie = os.path.join(dossier, "courbe_acceleration.png")
plt.savefig(sortie, dpi=300)
print(f"Courbe enregistrée dans {sortie}")
