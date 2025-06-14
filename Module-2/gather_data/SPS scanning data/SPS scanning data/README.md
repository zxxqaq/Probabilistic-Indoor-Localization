This data was gathered on a Galaxy A34 5G, running Android 14.

For cell 1, 6 and 8 we've done 10 scans in four different directions, the direction is recorded in the data, but you are not required to use it.

The filename of a scan is constructed as follows: SPSscan _ cell _ scannr _ datetime .csv

Every scan is a CSV file has the following columns:
| Value            | Description                                             		|
| ---------------- | ------------------------------------------------------------------	|
| BSSID            | MAC address of AP                                       		|
| SSID             | Name of network                                         		|
| level [dBm]      | RSSI of network                                         		|
| Frequency [MHz]  | Frequency band of network                               		|
| Compass          | Always 0                                                		|
| Compass filtered | LP filtered Compass direction of phone in degrees ([0, 360])       |
| Direction        | Compass direction quantized into 4 90 degree quadrants (0,1,2,3)  	|
