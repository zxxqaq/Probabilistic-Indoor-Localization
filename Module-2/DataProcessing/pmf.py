import pandas as pd
import numpy as np
import matplotlib.pyplot as plt
import os
def batch_convert_histograms_to_pmfs(input_folder, output_folder):
    """
    Batch read all CSV histogram files in the specified folder, call convert_histogram_to_pmf for conversion,
    and save the results to another specified folder.

    Parameters:
        input_folder: str, the folder path containing the original histogram CSV files
        output_folder: str, the folder path to save the converted PMF files
    """
    if not os.path.exists(output_folder):
        os.makedirs(output_folder)

    for filename in os.listdir(input_folder):
        if filename.endswith(".csv"):
            input_path = os.path.join(input_folder, filename)
            convert_histogram_to_pmf(input_path, output_folder)

def convert_histogram_to_pmf(csv_path, output_path):
    """
    Convert each row of RSSI histogram to PMF (Probability Mass Function), and save as a CSV file.
    Each row format: Cell, PMF1, PMF2, ..., PMF256
    """
    # Read the original histogram CSV
    df = pd.read_csv(csv_path,header=None)

    # Store each converted row
    pmf_rows = []

    for idx, row in df.iterrows():
        cell = row.iloc[0]  # cell name
        frequencies = row.iloc[1:].astype(int)  # histogram bin values
        total = frequencies.sum()

        # Normalize to PMF
        if total == 0:
            pmf = [0] * len(frequencies)
        else:
            pmf = (frequencies / total).tolist()

        pmf_rows.append([cell] + pmf)

    # Create a new DataFrame
    pmf_df = pd.DataFrame(pmf_rows)
    if not pmf_rows:
        print(f"⚠️ File {csv_path} has no valid data, skipped.")
        return
    pmf_df.columns = ["Cell"] + [f"PMF{i}" for i in range(len(pmf_df.columns) - 1)]

    # Generate output filename based on original CSV
    base_name = os.path.splitext(os.path.basename(csv_path))[0]
    output_file = os.path.join(output_path, f"{base_name}.csv")
    pmf_df.to_csv(output_file, index=False, header=False)

    return pmf_df


def plot_pmf_from_file(path, row):
    """
    Read from the specified PMF CSV file and plot the PMF for a given cell.

    Parameters:
        path: str, path to the PMF CSV file
        row: int, row index to plot (0-based cell index)
    """
    # Read the CSV (no header)
    df = pd.read_csv(path, header=None)

    # Get the target row
    data = df.iloc[row]
    cell_label = data.iloc[0]
    pmf_values = data.iloc[1:].astype(float).values

    # RSSI index to RSSI values
    rssi_bins = np.arange(len(pmf_values))
    rssi_values = (rssi_bins * 50.0 / 255.0) - 90

    # Plotting
    plt.figure(figsize=(10, 5))
    plt.bar(rssi_values, pmf_values, width=0.8, color="skyblue", edgecolor="k")
    plt.title(f"PMF of RSSI for {cell_label}")
    plt.xlabel("RSSI (dBm)")
    plt.ylabel("PMF")
    plt.grid(True)
    plt.tight_layout()
    plt.show()
