# Accuracy gates (new engine against `tools/engine_ref/ref.py`)
Set before the first device comparison.
| measure | meaning | gate |
|---|---|---|
| linear max | largest absolute error, linear light | <= 0.08 |
| linear mean | mean absolute error, linear light | <= 0.004 |
| OKLab excess | mean perceptual distance above what a perfect 8-bit image scores | <= 0.002 |
| banding | 99.5th percentile step in error between neighbours, 8-bit codes | <= 2.0 |

Classic output is measured with the same numbers as the baseline; it has no gate.
