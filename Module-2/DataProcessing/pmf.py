import pandas as pd
import numpy as np
import matplotlib.pyplot as plt
import os
def batch_convert_histograms_to_pmfs(input_folder, output_folder):
    """
    批量读取指定文件夹中的所有 CSV histogram 文件，调用 convert_histogram_to_pmf 进行转换，
    并将结果保存到另一个指定的文件夹中。

    参数：
        input_folder: str，包含原始 histogram CSV 文件的文件夹路径
        output_folder: str，转换后的 PMF 文件保存路径
    """
    if not os.path.exists(output_folder):
        os.makedirs(output_folder)

    for filename in os.listdir(input_folder):
        if filename.endswith(".csv"):
            input_path = os.path.join(input_folder, filename)
            convert_histogram_to_pmf(input_path, output_folder)

def convert_histogram_to_pmf(csv_path, output_path):
    """
    将每行 RSSI histogram 转换为 PMF（概率质量函数），并保存为 CSV 文件。
    每行格式为：Cell, PMF1, PMF2, ..., PMF256
    """
    # 读取原始 histogram CSV
    df = pd.read_csv(csv_path,header=None)

    # 存储转换后的每一行
    pmf_rows = []

    for idx, row in df.iterrows():
        cell = row.iloc[0]  # cell 名称
        frequencies = row.iloc[1:].astype(int)  # histogram bin 值
        total = frequencies.sum()

        # 归一化为 PMF
        if total == 0:
            pmf = [0] * len(frequencies)
        else:
            pmf = (frequencies / total).tolist()

        pmf_rows.append([cell] + pmf)

    # 创建新的 DataFrame
    pmf_df = pd.DataFrame(pmf_rows)
    if not pmf_rows:
        print(f"⚠️ 文件 {csv_path} 没有有效数据，已跳过。")
        return
    pmf_df.columns = ["Cell"] + [f"PMF{i}" for i in range(len(pmf_df.columns) - 1)]

    # 使用原始 CSV 文件名生成输出文件名
    base_name = os.path.splitext(os.path.basename(csv_path))[0]
    output_file = os.path.join(output_path, f"{base_name}.csv")
    pmf_df.to_csv(output_file, index=False, header=False)

    return pmf_df


def plot_pmf_from_file(path, row):
    """
    从指定 PMF CSV 文件中读取并绘制某个 cell 的 PMF 图。

    参数：
        path: str，PMF CSV 文件路径
        row: int，绘图的行号（第几个 cell，从 0 开始）
    """
    # 读取 CSV（无表头）
    df = pd.read_csv(path, header=None)

    # 获取该行
    data = df.iloc[row]
    cell_label = data.iloc[0]
    pmf_values = data.iloc[1:].astype(float).values

    # RSSI index → RSSI 值
    rssi_bins = np.arange(len(pmf_values))
    rssi_values = (rssi_bins * 50.0 / 255.0) - 90

    # 画图
    plt.figure(figsize=(10, 5))
    plt.bar(rssi_values, pmf_values, width=0.8, color="skyblue", edgecolor="k")
    plt.title(f"PMF of RSSI for {cell_label}")
    plt.xlabel("RSSI (dBm)")
    plt.ylabel("PMF")
    plt.grid(True)
    plt.tight_layout()
    plt.show()

