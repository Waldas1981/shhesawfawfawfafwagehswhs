title @s title {"text":"THE ABYSSAL RELICS","color":"dark_purple","bold":true}
title @s subtitle {"text":"Six ancient powers. One impossible weapon.","color":"light_purple","italic":true}
playsound minecraft:block.amethyst_block.chime master @s ~ ~ ~ 0.8 0.7
give @s abyssal_relics:storm_core 1
give @s abyssal_relics:frost_core 1
give @s abyssal_relics:ember_core 1
give @s abyssal_relics:tide_core 1
give @s abyssal_relics:earth_core 1
give @s abyssal_relics:void_core 1
give @s abyssal_relics:stormcaller 1
give @s abyssal_relics:frostbite 1
give @s abyssal_relics:emberfall 1
give @s abyssal_relics:tidebreaker 1
give @s abyssal_relics:earthshatter 1
give @s abyssal_relics:voidwalker 1
give @s abyssal_relics:abyssal_archon 1
tellraw @s {"text":"Creative mode is enabled. Your inventory now has all six relics, their cores, and the Abyssal Archon. Press E to open inventory; right-click to use relic abilities; sneak and right-click with the Archon.","color":"light_purple"}
tellraw @s {"text":"Field guide — Stormcaller: Ender Dragon. Frostbite: Wither. Tidebreaker: Elder Guardian at an ocean monument. Earthshatter: Warden in the Deep Dark. Emberfall: rare Blaze drop. Voidwalker: rare Enderman drop.","color":"gray"}
tellraw @s {"text":"In Survival, defeat the listed enemies to collect cores, then craft each relic using its recipe. Combine all six relics with a Nether Star, Beacon, and Dragon Egg to craft the Archon.","color":"gray"}
tag @s add abyssal_relics_seen
