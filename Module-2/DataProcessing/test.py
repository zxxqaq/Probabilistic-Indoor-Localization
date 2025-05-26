import pandas as pd
import csv

def compute_per_cell_accuracy(csv_path):
    """
    Reads a CSV file where each row's first column is the correct label
    and the second column is the predicted label. Computes per-cell accuracy.

    Parameters:
        csv_path (str): Path to the CSV file.

    Returns:
        pd.DataFrame: A DataFrame with columns ['correct', 'accuracy'].
    """
    correct = []
    predicted = []

    with open(csv_path, 'r') as file:
        for line in file:
            parts = line.strip().split(',')
            if len(parts) >= 2:
                correct.append(parts[0])
                predicted.append(parts[1])

    df = pd.DataFrame({'correct': correct, 'predicted': predicted})

    # Group by correct label and compute prediction accuracy
    cell_accuracy = df.groupby('correct').apply(
        lambda group: (group['correct'] == group['predicted']).mean()
    ).reset_index(name='accuracy')

    return cell_accuracy


def extract_bssid_from_test_result(test_result_path, pmf_path):
    """
    处理 test_result.csv：提取 cell2 和 cell3 可检测到的 BSSID，交叉 PMF 过滤。

    参数:
        test_result_path (str): 测试结果 CSV 文件路径
        pmf_path (str): PMF 文件夹路径

    打印:
        cell2 的 BSSID 列表
        cell3 的 BSSID 列表
    """
    cell1_rows = []
    cell2_rows = []
    cell3_rows = []

    # 用内置 csv 模块逐行读取
    with open(test_result_path, 'r') as f:
        reader = csv.reader(f)
        for row in reader:
            if len(row) < 3:
                continue
            if row[0] == 'cell1':
                cell1_rows.append(row)
            elif row[0] == 'cell2':
                cell2_rows.append(row)
            elif row[0] == 'cell3':
                cell3_rows.append(row)

    def extract_bssids(rows):
        bssid_set = set()
        for row in rows:
            for item in row[2:]:  # 第三列开始
                if ':' in item:
                    bssid = ':'.join(item.split(':')[:-1])
                    bssid_set.add(bssid)
        return bssid_set
    cell1_bssids = extract_bssids(cell1_rows)
    cell2_bssids = extract_bssids(cell2_rows)
    cell3_bssids = extract_bssids(cell3_rows)

    # 获取 PMF 中出现过的 BSSID（文件名）
    import os
    pmf_bssids = set()
    for filename in os.listdir(pmf_path):
        if filename.endswith('.csv'):
            bssid = filename.replace('histogram_', '').replace('.csv', '').replace('_', ':')
            pmf_bssids.add(bssid)

    # 过滤 PMF 中存在的 BSSID
    filtered_cell1_bssids = sorted(cell1_bssids & pmf_bssids)
    filtered_cell2_bssids = sorted(cell2_bssids & pmf_bssids)
    filtered_cell3_bssids = sorted(cell3_bssids & pmf_bssids)
    print("📡 Cell1 可用 BSSID：", filtered_cell1_bssids)
    print("📡 Cell2 可用 BSSID：", filtered_cell2_bssids)
    print("📡 Cell3 可用 BSSID：", filtered_cell3_bssids)

    # 取三个组的交集
    common_bssids = sorted(set(filtered_cell1_bssids) & set(filtered_cell2_bssids) & set(filtered_cell3_bssids))
    print("✅ 三个 Cell 共有的 BSSID：")
    for bssid in common_bssids:
        print(bssid)

    return filtered_cell1_bssids, filtered_cell2_bssids, filtered_cell3_bssids, common_bssids

def get_unique_cell3_bssids(filtered_cell1_bssids, filtered_cell2_bssids, filtered_cell3_bssids):
    """
    返回只在 cell3 中出现，而不在 cell1 和 cell2 中出现的 BSSID，并按字典序排序。
    """
    unique_bssids = sorted(set(filtered_cell3_bssids) - set(filtered_cell1_bssids) - set(filtered_cell2_bssids))
    print("🆕 仅 Cell2 独有的 BSSID：")
    for bssid in unique_bssids:
        print(bssid)
    return unique_bssids


def extract_cell9_from_test_result(test_result_path, pmf_path):
    cell1_rows = []
    cell4_rows = []
    cell9_rows = []

    # 用内置 csv 模块逐行读取
    with open(test_result_path, 'r') as f:
        reader = csv.reader(f)
        for row in reader:
            if len(row) < 3:
                continue
            if row[0] == 'cell1':
                cell1_rows.append(row)
            elif row[0] == 'cell4':
                cell4_rows.append(row)
            elif row[0] == 'cell9':
                cell9_rows.append(row)

    def extract_bssids(rows):
        bssid_set = set()
        for row in rows:
            for item in row[2:]:  # 第三列开始
                if ':' in item:
                    bssid = ':'.join(item.split(':')[:-1])
                    bssid_set.add(bssid)
        return bssid_set
    cell1_bssids = extract_bssids(cell1_rows)
    cell4_bssids = extract_bssids(cell4_rows)
    cell9_bssids = extract_bssids(cell9_rows)

    # 获取 PMF 中出现过的 BSSID（文件名）
    import os
    pmf_bssids = set()
    for filename in os.listdir(pmf_path):
        if filename.endswith('.csv'):
            bssid = filename.replace('histogram_', '').replace('.csv', '').replace('_', ':')
            pmf_bssids.add(bssid)

    # 过滤 PMF 中存在的 BSSID
    filtered_cell1_bssids = sorted(cell1_bssids & pmf_bssids)
    filtered_cell4_bssids = sorted(cell4_bssids & pmf_bssids)
    filtered_cell9_bssids = sorted(cell9_bssids & pmf_bssids)
    print("📡 Cell1 可用 BSSID：", filtered_cell1_bssids)
    print("📡 Cell4 可用 BSSID：", filtered_cell4_bssids)
    print("📡 Cell9 可用 BSSID：", filtered_cell9_bssids)

    # 取三个组的交集
    common_bssids = sorted(set(filtered_cell1_bssids) & set(filtered_cell4_bssids) & set(filtered_cell9_bssids))
    print("✅ 三个 Cell 共有的 BSSID：")
    for bssid in common_bssids:
        print(bssid)

    return filtered_cell1_bssids, filtered_cell4_bssids, filtered_cell9_bssids, common_bssids

def get_unique_cell9_bssids(filtered_cell1_bssids, filtered_cell4_bssids, filtered_cell9_bssids):
    unique_bssids = sorted(set(filtered_cell9_bssids) - set(filtered_cell1_bssids))
    print("🆕 仅 Cell1 独有的 BSSID：")
    for bssid in unique_bssids:
        print(bssid)
    return unique_bssids
