import pandas as pd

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