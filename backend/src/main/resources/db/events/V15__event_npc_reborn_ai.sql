-- One Reborn AI and its settings (2026-11-20): the level is now
-- reborn-<skill>-<hidden|open>-<first|auto>-<noterrain|terrain>. The old "reborn" (first Pokémon leads) and
-- "reborn_tweak" (it picks its lead) keep their behaviour: the opponent's team hidden, Reborn's fields ignored.
ALTER TABLE event_npcs ALTER COLUMN ai TYPE VARCHAR(48);
UPDATE event_npcs SET ai = 'reborn-best-hidden-first-noterrain' WHERE ai = 'reborn';
UPDATE event_npcs SET ai = 'reborn-best-hidden-auto-noterrain' WHERE ai = 'reborn_tweak';
