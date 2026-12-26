"""Writes the blockstate and item model of every prism cube. All twenty share the animated rainbow prism models
(floor, 22.5, 45 and 67.5 degrees, and wall).

Run: python tools/art/build_prism_cubes.py
"""
import json
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/spectrobesreforged'
NS = 'spectrobesreforged'
CUBES = ['alpha', 'beta', 'gamma', 'delta', 'epsilon', 'zeta', 'eta', 'theta', 'iota', 'kappa', 'lambda', 'mu', 'nu',
         'xi', 'omicron', 'pi', 'rho', 'sigma', 'tau', 'upsilon']
# PrismCubeBlock poses: 0-15 floor rotations in 22.5 degree steps (block models only rotate in 90 degree steps,
# so the in-between angles use pre-rotated models; 67.5 is a 90 degree turn minus 22.5), 16-19 wall faces.
POSES = {pose: (['', '_22', '_45', '_67'][pose % 4], ((pose // 4) + (1 if pose % 4 == 3 else 0)) % 4 * 90) for pose in range(16)}
POSES.update({16 + i: ('_wall', i * 90) for i in range(4)})


def write_json(path, data):
    path.write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')


def main():
    for name in CUBES:
        cube = f'cube_{name}'
        write_json(ASSETS / f'blockstates/{cube}.json', {'variants': {
            f'pose={pose}': {'model': f'{NS}:block/cubo_prisma{suffix}', 'y': y} for pose, (suffix, y) in POSES.items()}})
        write_json(ASSETS / f'models/item/{cube}.json', {'parent': f'{NS}:block/cubo_prisma'})
    print(f'{len(CUBES)} cubes')


if __name__ == '__main__':
    main()
