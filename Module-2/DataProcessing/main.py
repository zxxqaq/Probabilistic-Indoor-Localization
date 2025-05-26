import os
import pandas as pd
import filter_repeat
import shutil
import gaussian
import pmf
import test


def filter_out_oneline(source_folder, target_folder):
    """
    Read CSV files from the source_folder, filter out files that contain only one line,
    and save the remaining files to the target_folder.

    Parameters:
        source_folder (str): The path to the folder containing the original CSV files
        target_folder (str): The path to the new folder for filtered CSV files
    """
    # Create the target folder if it doesn't exist
    os.makedirs(target_folder, exist_ok=True)

    # Iterate over all CSV files in the folder
    for filename in os.listdir(source_folder):
        if filename.endswith(".csv"):
            file_path = os.path.join(source_folder, filename)
            try:
                with open(file_path, "r") as f:
                    lines = f.readlines()
                if len(lines) > 1:
                    # Copy to the target folder
                    shutil.copy(file_path, os.path.join(target_folder, filename))
                    print(f"✅ 保留: {filename}，共 {len(lines)} 行")
                else:
                    print(f"❌ 忽略: {filename}，只有 {len(lines)} 行")
            except Exception as e:
                print(f"⚠️ 读取 {filename} 时出错: {e}")

def merge_histogram_files(source_folder, target_folder):
    for filename in os.listdir(source_folder):
        if filename.startswith("histogram") and filename.endswith(".csv"):
            source_path = os.path.join(source_folder, filename)
            target_path = os.path.join(target_folder, filename)
            try:
                with open(source_path, "r") as src_file:
                    content = src_file.read()
                if os.path.exists(target_path):
                    with open(target_path, "a") as tgt_file:
                        tgt_file.write(content)
                else:
                    with open(target_path, "w") as tgt_file:
                        tgt_file.write(content)
            except Exception as e:
                print(f"处理文件 {filename} 时出错：{e}")

def merge_histogram_folders(folder1, folder2, output_folder):
    os.makedirs(output_folder, exist_ok=True)
    files1 = {f for f in os.listdir(folder1) if f.startswith("histogram") and f.endswith(".csv")}
    files2 = {f for f in os.listdir(folder2) if f.startswith("histogram") and f.endswith(".csv")}
    common_files = files1 & files2

    excluded_files1 = files1 - common_files
    excluded_files2 = files2 - common_files

    if excluded_files1:
        print("以下文件只出现在 folder1 中，未被合并：")
        for f in sorted(excluded_files1):
            print("  ", f)
    if excluded_files2:
        print("以下文件只出现在 folder2 中，未被合并：")
        for f in sorted(excluded_files2):
            print("  ", f)


    for filename in common_files:
        path1 = os.path.join(folder1, filename)
        path2 = os.path.join(folder2, filename)
        output_path = os.path.join(output_folder, filename)

        try:
            df1 = pd.read_csv(path1, header=None)
            df2 = pd.read_csv(path2, header=None)

            merged = {}

            for _, row in df1.iterrows():
                label = str(row[0]).strip()
                values = [int(v) if str(v).isdigit() else 0 for v in row[1:]]
                merged[label] = values

            for _, row in df2.iterrows():
                label = str(row[0]).strip()
                values = [int(v) if str(v).isdigit() else 0 for v in row[1:]]
                if label in merged:
                    merged[label] = [a + b for a, b in zip(merged[label], values)]
                else:
                    merged[label] = values

            with open(output_path, "w") as out_file:
                for label, values in merged.items():
                    line = label + "," + ",".join(str(v) for v in values) + "\n"
                    out_file.write(line)

        except Exception as e:
            print(f"合并文件 {filename} 失败：{e}")


def main():
    # Set the folder path containing histogram CSV files
    folder_path = "/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/data"  # ← 这里改成你的文件夹路径

    # Initialize the cell count dictionary
    cell_counts = {f"cell{i}": 0 for i in range(1, 11)}  # cell1 到 cell10

    # Traverse all CSV files in the folder
    for filename in os.listdir(folder_path):
        if filename.startswith("histogram") and filename.endswith(".csv"):
            filepath = os.path.join(folder_path, filename)
            try:
                df = pd.read_csv(filepath, header=None)
                for index, row in df.iterrows():
                    cell_label = row[0]
                    if cell_label in cell_counts:
                        total = sum(int(v) for v in row[1:] if str(v).isdigit())
                        cell_counts[cell_label] += total
            except Exception as e:
                print(f"读取文件失败 {filename}：{e}")

    # Print the occurrence count of each cell
    print("各 cell 出现次数统计：")
    for cell, count in sorted(cell_counts.items()):
        print(f"{cell}: {count}")

def count_csv_files(folder_path):
    """
    Count the number of CSV files in the given folder.

    Parameters:
    - folder_path (str): The path to the folder.

    Returns:
    - int: The number of CSV files in the folder.
    """
    count = 0
    for filename in os.listdir(folder_path):
        if filename.lower().endswith('.csv'):
            count += 1
    return count

# Example usage
# folder = "/path/to/your/folder"
# print(f"Number of CSV files: {count_csv_files(folder)}")

if __name__ == "__main__":
    folder = "/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/data"
    print(f"Number of CSV files: {count_csv_files(folder)}")

    # ############
    # result = test.compute_per_cell_accuracy("/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/test_data/test_results_3_alg.csv")
    # print(result)


