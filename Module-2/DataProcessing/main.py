import os
import pandas as pd
import filter_repeat
import shutil
import gaussian
import pmf

def filter_out_oneline(source_folder, target_folder):
    """
    读取 source_folder 中的 CSV 文件，过滤掉只有一行的文件，
    将其余文件保存到 target_folder 中。

    Parameters:
        source_folder (str): 原始 CSV 文件所在的文件夹路径
        target_folder (str): 用于存放过滤后 CSV 文件的新文件夹路径
    """
    # 创建目标文件夹（如果不存在）
    os.makedirs(target_folder, exist_ok=True)

    # 遍历文件夹中的所有 CSV 文件
    for filename in os.listdir(source_folder):
        if filename.endswith(".csv"):
            file_path = os.path.join(source_folder, filename)
            try:
                with open(file_path, "r") as f:
                    lines = f.readlines()
                if len(lines) > 1:
                    # 拷贝到目标文件夹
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
    # 设置包含 histogram CSV 文件的文件夹路径
    folder_path = "/Users/xianzhang/Documents/sps/data_timeslot"  # ← 这里改成你的文件夹路径

    # 初始化 cell 计数字典
    cell_counts = {f"cell{i}": 0 for i in range(1, 11)}  # cell1 到 cell10

    # 遍历文件夹中所有 CSV 文件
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

    # 打印每个 cell 的出现次数
    print("各 cell 出现次数统计：")
    for cell, count in sorted(cell_counts.items()):
        print(f"{cell}: {count}")


if __name__ == "__main__":
    pmf.batch_convert_histograms_to_pmfs("/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/data", "/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/pmf")
    # pmf.convert_histogram_to_pmf("/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/data/histogram_1c_28_af_61_df_01.csv", "/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/pmf")
    # pmf.plot_pmf_from_file("/Users/xianzhang/Documents/sps/smart-phone-sensing/Module-2/gather_data/pmf/histogram_1c_28_af_61_df_01.csv",1)

    # csv_file = "/Users/xianzhang/Documents/sps/data_trim_one_and_two_line/histogram_1c_28_af_61_df_00.csv"
    # param_file = "gaussian_parameters.txt"
    # plot_folder = "/Users/xianzhang/Documents/sps/plot"
    #
    # gaussian.extract_gaussian_parameters(csv_file, param_file)
    # gaussian.plot_gaussian_fit(csv_file, plot_folder)



    # filter_out_oneline("/Users/xianzhang/Documents/sps/data_filter", "/Users/xianzhang/Documents/sps/data_trim_oneline")
    # filter_repeat.filter_repeated_SSID()
    # merge_histogram_folders("/Users/xianzhang/Documents/sps/data_timeslot", "/Users/xianzhang/Documents/sps/data_timeslot3", "/Users/xianzhang/Documents/sps/data")
    # main()
    # merge_histogram_files("/Users/xianzhang/Desktop/untitled folder", "/Users/xianzhang/Documents/sps/data_timeslot1")