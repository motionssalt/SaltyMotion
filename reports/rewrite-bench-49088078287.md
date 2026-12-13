# rewrite bench run 49088078287

```
java 17.0.21.1 cpus=4 os=Linux
xml-parse 5 layers 2 fx 4 kf           bytes=    2253  mean=0.239 ms
xml-parse 30 layers 3 fx 8 kf          bytes=   21293  mean=0.593 ms
xml-parse 150 layers 4 fx 16 kf        bytes=  180734  mean=2.055 ms
xml-parse 600 layers 4 fx 16 kf        bytes=  723341  mean=6.485 ms
jpeg85 1080x1920  encoded=134 KiB  encode=39.46 ms  decode=18.40 ms  (raw RGBA would be 8100 KiB)
jpeg85 540x960  encoded=37 KiB  encode=10.22 ms  decode=4.89 ms  (raw RGBA would be 2025 KiB)
jpeg85 270x480  encoded=10 KiB  encode=2.79 ms  decode=1.35 ms  (raw RGBA would be 506 KiB)
frame budget: 30fps=33.33 ms, 60fps=16.67 ms
```
