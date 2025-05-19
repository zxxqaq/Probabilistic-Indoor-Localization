import pandas as pd
import numpy as np
from scipy.stats import norm
import matplotlib.pyplot as plt
from pathlib import Path

def extract_gaussian_parameters(csv_path, output_path):
    """
    从CSV中读取每个cell的RSSI频率分布，拟合高斯分布，并将结果保存为文本文件。
    每行格式为：cell_label,mu,sigma
    """
    df = pd.read_csv(csv_path, header=None)

    def index_to_rssi(index):
        return (index * 50.0 / 255.0) - 90

    results = []

    for idx, row in df.iterrows():
        cell = row.iloc[0]
        frequencies = row.iloc[1:].astype(int)
        indices = np.arange(len(frequencies))
        rssi_values = index_to_rssi(indices)
        rssi_samples = np.repeat(rssi_values, frequencies)

        if len(rssi_samples) < 2:
            continue

        mu, sigma = norm.fit(rssi_samples)
        results.append((cell, mu, sigma))

    with open(output_path, 'w') as f:
        for cell, mu, sigma in results:
            f.write(f"{cell},{mu:.4f},{sigma:.4f}\n")

    return results



def plot_gaussian_fit(csv_path, output_dir):
    """
    读取CSV中每个cell的RSSI频率分布，拟合高斯分布并保存拟合图像到指定文件夹。
    图片命名格式为：cell_muXX_sigmaYY.png
    """
    df = pd.read_csv(csv_path,header=None)

    def index_to_rssi(index):
        return (index * 50.0 / 255.0) - 90

    output_folder = Path(output_dir)
    output_folder.mkdir(parents=True, exist_ok=True)

    for idx, row in df.iterrows():
        cell = row.iloc[0]
        frequencies = row.iloc[1:].astype(int)
        indices = np.arange(len(frequencies))
        rssi_values = index_to_rssi(indices)
        rssi_samples = np.repeat(rssi_values, frequencies)

        if len(rssi_samples) < 2:
            continue

        mu, sigma = norm.fit(rssi_samples)

        plt.figure(figsize=(8, 5))
        plt.hist(rssi_samples, bins=40, density=True, alpha=0.6, color='skyblue', label='Histogram')
        x = np.linspace(min(rssi_samples), max(rssi_samples), 100)
        plt.plot(x, norm.pdf(x, mu, sigma), 'r-', label=f"Fit N(μ={mu:.2f}, σ={sigma:.2f})")
        plt.title(f"Cell: {cell}")
        plt.xlabel("RSSI (dBm)")
        plt.ylabel("Density")
        plt.legend()
        plt.grid(True)
        plt.tight_layout()

        filename = f"{cell}_mu{mu:.2f}_sigma{sigma:.2f}.png"
        plt.savefig(output_folder / filename)
        plt.close()