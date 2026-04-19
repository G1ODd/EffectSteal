package yourname.effects;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;

import java.util.*;

public class EffectPlugin extends JavaPlugin implements Listener {

    private final Random random = new Random();

    private final Map<UUID, Map<PotionEffectType, PotionEffect>> buffs = new HashMap<>();
    private final Map<UUID, PotionEffectType> debuffs = new HashMap<>();

    private NamespacedKey essenceKey;

    private final List<PotionEffectType> goodEffects = Arrays.asList(
            PotionEffectType.SPEED,
            PotionEffectType.STRENGTH,
            PotionEffectType.REGENERATION,
            PotionEffectType.HASTE,
            PotionEffectType.JUMP_BOOST,
            PotionEffectType.RESISTANCE
    );

    private final List<PotionEffectType> badEffects = Arrays.asList(
            PotionEffectType.SLOWNESS,
            PotionEffectType.WEAKNESS,
            PotionEffectType.POISON,
            PotionEffectType.BLINDNESS,
            PotionEffectType.HUNGER
    );

    private final Map<PotionEffectType, Material> essenceColors = new HashMap<>();

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        essenceKey = new NamespacedKey(this, "essence_type");
        setupColors();
    }

    private void setupColors() {
        essenceColors.put(PotionEffectType.SPEED, Material.LIGHT_BLUE_DYE);
        essenceColors.put(PotionEffectType.STRENGTH, Material.RED_DYE);
        essenceColors.put(PotionEffectType.REGENERATION, Material.PINK_DYE);
        essenceColors.put(PotionEffectType.HASTE, Material.YELLOW_DYE);
        essenceColors.put(PotionEffectType.JUMP_BOOST, Material.LIME_DYE);
        essenceColors.put(PotionEffectType.RESISTANCE, Material.GRAY_DYE);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (!(sender instanceof Player player)) return true;

        if (args.length == 1) {
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) return true;
            applyBuff(target);
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
            handleRemove(player, args[1]);
            return true;
        }

        return true;
    }

    private void applyBuff(Player player) {

        UUID id = player.getUniqueId();
        buffs.putIfAbsent(id, new HashMap<>());

        PotionEffectType type = goodEffects.get(random.nextInt(goodEffects.size()));

        if (buffs.get(id).containsKey(type)) return;

        PotionEffect effect = new PotionEffect(type, Integer.MAX_VALUE, 0);
        player.addPotionEffect(effect);
        buffs.get(id).put(type, effect);
    }

    private void handleRemove(Player player, String name) {

        UUID id = player.getUniqueId();

        if (!buffs.containsKey(id)) return;

        PotionEffectType type = PotionEffectType.getByName(name.toUpperCase());
        if (type == null || !buffs.get(id).containsKey(type)) return;

        player.removePotionEffect(type);
        buffs.get(id).remove(type);

        player.getInventory().addItem(createEssence(type));
    }

    private ItemStack createEssence(PotionEffectType effect) {

        Material mat = essenceColors.getOrDefault(effect, Material.WHITE_DYE);

        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName("§b" + effect.getName() + " Essence");

        meta.getPersistentDataContainer().set(
                essenceKey,
                PersistentDataType.STRING,
                effect.getName()
        );

        item.setItemMeta(meta);
        return item;
    }

    private boolean isEssence(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;

        return item.getItemMeta().getPersistentDataContainer().has(
                essenceKey,
                PersistentDataType.STRING
        );
    }

    private PotionEffectType getEffect(ItemStack item) {
        String name = item.getItemMeta().getPersistentDataContainer().get(
                essenceKey,
                PersistentDataType.STRING
        );
        return PotionEffectType.getByName(name);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent e) {

        if (e.getHand() != EquipmentSlot.HAND) return;

        if (e.getAction() != Action.RIGHT_CLICK_AIR &&
                e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player p = e.getPlayer();
        ItemStack item = e.getItem();

        if (!isEssence(item)) return;

        PotionEffectType type = getEffect(item);

        UUID id = p.getUniqueId();
        buffs.putIfAbsent(id, new HashMap<>());

        if (buffs.get(id).containsKey(type)) return;

        PotionEffect effect = new PotionEffect(type, Integer.MAX_VALUE, 0);
        p.addPotionEffect(effect);
        buffs.get(id).put(type, effect);

        item.setAmount(item.getAmount() - 1);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {

        Player dead = e.getEntity();
        Player killer = dead.getKiller();

        PotionEffectType debuff = badEffects.get(random.nextInt(badEffects.size()));
        dead.addPotionEffect(new PotionEffect(debuff, Integer.MAX_VALUE, 0));
        debuffs.put(dead.getUniqueId(), debuff);

        if (killer == null) return;

        UUID deadId = dead.getUniqueId();
        UUID killerId = killer.getUniqueId();

        buffs.putIfAbsent(killerId, new HashMap<>());

        if (buffs.containsKey(deadId)) {
            for (PotionEffectType type : buffs.get(deadId).keySet()) {

                if (buffs.get(killerId).containsKey(type)) continue;

                PotionEffect effect = new PotionEffect(type, Integer.MAX_VALUE, 0);
                killer.addPotionEffect(effect);
                buffs.get(killerId).put(type, effect);
            }
        }
    }
}
