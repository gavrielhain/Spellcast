"""Times shared by the sound scripts, in seconds. The pictures' times are in `Film` (TrailerShots.kt)."""
SR = 44100
LENGTH = 45.0
BEAT = 0.5  # 120 BPM

BOOM, TITLE = 3.5, 5.0            # the rune explodes; the title slams in
GROOVE = 7.0                      # drums start with "DRAW YOUR MAGIC"
COMBOS = 14.0                     # "MASTER 300+ COMBOS"
COMBO_HITS = (15.5, 17.0)
TRIPLE, TRIPLE_GO, TRIPLE_HIT = 18.0, 19.0, 20.55
BOSSES = 22.0                     # "DEFEAT LEGENDARY BOSSES"
BOSS_CUTS = (23.0, 23.75, 24.5, 25.25)
MEGA, ROAR = 26.0, 26.75
HEROES = 29.0
PHONES = 33.0
FINALE, BLAST, FLASH, LOGO, CTA = 36.5, 38.6, 39.0, 39.5, 41.5

# Narration: (start, text, gain)
LINES = [
    (0.20, "In a world, where magic is drawn by hand...", 1.0),
    (6.00, "Every shape, is a spell.", 1.12),
    (9.10, "Master the elements.", 1.0),
    (13.85, "Unleash devastating combos.", 1.0),
    (21.95, "Face legendary bosses.", 1.0),
    (33.05, "Or challenge your friends.", 1.0),
    (39.75, "Spellcast.", 1.05),
    (40.75, "Draw your destiny.", 1.05),
]
