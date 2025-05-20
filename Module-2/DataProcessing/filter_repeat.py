import os
import pandas as pd
import numpy as np
from collections import defaultdict

INPUT_DIR = "/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/data"
OUTPUT_DIR = "/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/data_filter"
os.makedirs(OUTPUT_DIR, exist_ok=True)

SIMILARITY_THRESHOLD = 10  # 每行差值平均不超过10才视为相似

def extract_bssid_from_filename(filename):
    parts = filename.replace(".csv", "").split("_")[1:]
    bssid = ":".join(parts)
    return bssid.lower()

def bssid_prefix(bssid):
    return ":".join(bssid.split(":")[:5])

def load_file_matrix(path):
    df = pd.read_csv(path, header=None)
    return df.iloc[:, 1:].values.astype(int)  # 去除第一列label

def is_similar(matrix1, matrix2):
    if matrix1.shape != matrix2.shape:
        return False
    diffs = np.abs(matrix1 - matrix2)
    mean_diff = np.mean(diffs)
    return mean_diff < SIMILARITY_THRESHOLD

def measure_discriminative_power(matrix):
    # 计算每列的方差之和（不同 cell 在每个 BSSID 上的区别）
    return np.sum(np.var(matrix, axis=0))

def filter_repeated_SSID():
    # 获取所有文件
    all_files = []
    for fname in os.listdir(INPUT_DIR):
        if fname.startswith("histogram_") and fname.endswith(".csv"):
            bssid = extract_bssid_from_filename(fname)
            prefix = bssid_prefix(bssid)
            all_files.append((fname, bssid, prefix))

    processed_files = set()

    for i, (fname_i, bssid_i, prefix_i) in enumerate(all_files):
        df_check = pd.read_csv(os.path.join(INPUT_DIR, fname_i), header=None)
        cells_check = set(df_check.iloc[:, 0])

        if fname_i in processed_files:
            continue

        path_i = os.path.join(INPUT_DIR, fname_i)
        mat_i = load_file_matrix(path_i)
        group = [(fname_i, bssid_i, mat_i)]
        processed_files.add(fname_i)

        # 尝试与后续文件比较内容相似性
        # 三重判断：prefix 相同、cell 集合相同、内容相似
        for j in range(i + 1, len(all_files)):
            fname_j, bssid_j, prefix_j = all_files[j]
            if fname_j in processed_files or prefix_j != prefix_i:
                continue

            path_j = os.path.join(INPUT_DIR, fname_j)
            mat_j = load_file_matrix(path_j)

            # 判断是否包含相同 cell 标签（第一列）
            df_i = pd.read_csv(path_i, header=None)
            df_j = pd.read_csv(path_j, header=None)
            cells_i = set(df_i.iloc[:, 0])
            cells_j = set(df_j.iloc[:, 0])
            if cells_i != cells_j:
                continue

            # 判断是否相似（每行均值差不大）
            if is_similar(mat_i, mat_j):
                group.append((fname_j, bssid_j, mat_j))
                processed_files.add(fname_j)

        # 如果该文件没有与任何其他文件相似，就自己组成一组
        if len(group) == 1:
            print(f"{fname_i} has no similar files. Will keep it as-is.\n")
            best_file = fname_i  # 🟢 就让它自己成为 best file
            best_score = 0.0  # ✅ 加这一行，避免未定义
        else:
            # 选择最有“区分度”的文件
            best_file = None
            best_score = None

            for fname, bssid, matrix in group:
                score = measure_discriminative_power(matrix)
                print(f"{fname} (BSSID {bssid}) -> Discriminative Score: {score:.2f}")
                if best_score is None or score > best_score:
                    best_score = score
                    best_file = fname

        if best_file:
            df = pd.read_csv(os.path.join(INPUT_DIR, best_file), header=None)
            df.to_csv(os.path.join(OUTPUT_DIR, best_file), index=False, header=False)
            print(f"✅ Selected {best_file} as best in group {prefix_i} with score {best_score:.2f}\n")