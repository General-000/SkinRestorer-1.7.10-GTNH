package com.suiranoil.skinrestorer.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import com.suiranoil.skinrestorer.config.SkinConfig;
import com.suiranoil.skinrestorer.model.SkinData;
import com.suiranoil.skinrestorer.service.SkinService;

public class CommandSkin extends CommandBase {

    @Override
    public String getCommandName() {
        return "skin";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/skin help";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return Math.max(0, SkinConfig.commandPermissionLevel);
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        if (!SkinConfig.commandEnabled) {
            return false;
        }
        if (SkinConfig.commandPermissionLevel <= 0) {
            return true;
        }
        return isOpOrHasPermission(sender, SkinConfig.commandPermissionLevel);
    }

    private boolean isOpOrHasPermission(ICommandSender sender, int requiredLevel) {
        if (requiredLevel <= 0) {
            return true;
        }
        if (!(sender instanceof EntityPlayerMP)) {
            // Server console and command blocks are always allowed
            return true;
        }
        EntityPlayerMP player = (EntityPlayerMP) sender;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return true;
        }
        if (server.getConfigurationManager() != null) {
            return server.getConfigurationManager().func_152596_g(player.getGameProfile());
        }
        return false;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(sender);
            return;
        }

        String sub = args[0].toLowerCase();

        if ("set".equals(sub)) {
            handleSet(sender, args);
        } else if ("clear".equals(sub) || "reset".equals(sub)) {
            handleClear(sender, args);
        } else if ("update".equals(sub) || "refresh".equals(sub)) {
            handleUpdate(sender, args);
        } else if ("url".equals(sub)) {
            handleUrlShortcut(sender, args);
        } else {
            // Shorthand: /skin <username> -> try mojang/ely.by
            handleShorthand(sender, args);
        }
    }

    private void handleSet(ICommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "Использование: /skin set <mojang|ely.by|web> <ник|url> [игрок]"));
            return;
        }

        String provider = args[1].toLowerCase();

        if ("web".equals(provider)) {
            // /skin set web <classic|slim> <url> [target]
            if (args.length < 4) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "Использование: /skin set web <classic|slim> <url> [игрок]"));
                return;
            }
            String model = args[2].toLowerCase();
            String url = args[3];
            String targetName = args.length >= 5 ? args[4] : null;

            EntityPlayerMP target = resolveTarget(sender, targetName);
            if (target == null) return;

            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] Загрузка скина по веб-ссылке..."));
            SkinService.getInstance().setSkinAsync(target.getUniqueID(), target.getCommandSenderName(), "web", url, model, new SkinService.SkinCallback() {
                @Override
                public void onSuccess(SkinData data) {
                    sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "[SkinRestorer] Скин для " + target.getCommandSenderName() + " успешно установлен из Web (" + model + ")!"));
                }

                @Override
                public void onFailure(String reason) {
                    sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] " + reason));
                }
            });
            return;
        }

        // mojang or ely.by
        String username = args[2];
        String targetName = args.length >= 4 ? args[3] : null;

        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] Поиск скина для \"" + username + "\" через " + provider + "..."));
        SkinService.getInstance().setSkinAsync(target.getUniqueID(), target.getCommandSenderName(), provider, username, "classic", new SkinService.SkinCallback() {
            @Override
            public void onSuccess(SkinData data) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "[SkinRestorer] Скин для " + target.getCommandSenderName() + " обновлен через " + provider + " (" + username + ")!"));
            }

            @Override
            public void onFailure(String reason) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] " + reason));
            }
        });
    }

    private void handleClear(ICommandSender sender, String[] args) {
        String targetName = args.length >= 2 ? args[1] : null;
        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        SkinService.getInstance().clearSkin(target.getUniqueID(), target.getCommandSenderName());
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "[SkinRestorer] Скин для " + target.getCommandSenderName() + " сброшен на стандартный."));
    }

    private void handleUpdate(ICommandSender sender, String[] args) {
        String targetName = args.length >= 2 ? args[1] : null;
        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] Обновление скина для " + target.getCommandSenderName() + "..."));
        SkinService.getInstance().refreshSkinAsync(target.getUniqueID(), target.getCommandSenderName(), new SkinService.SkinCallback() {
            @Override
            public void onSuccess(SkinData data) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "[SkinRestorer] Скин для " + target.getCommandSenderName() + " успешно обновлен!"));
            }

            @Override
            public void onFailure(String reason) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] " + reason));
            }
        });
    }

    private void handleUrlShortcut(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "Использование: /skin url <url> [classic|slim] [игрок]"));
            return;
        }
        String url = args[1];
        String model = (args.length >= 3 && "slim".equalsIgnoreCase(args[2])) ? "slim" : "classic";
        String targetName = args.length >= 4 ? args[3] : (args.length >= 3 && !"slim".equalsIgnoreCase(args[2]) && !"classic".equalsIgnoreCase(args[2]) ? args[2] : null);

        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] Загрузка скина по ссылке..."));
        SkinService.getInstance().setSkinAsync(target.getUniqueID(), target.getCommandSenderName(), "web", url, model, new SkinService.SkinCallback() {
            @Override
            public void onSuccess(SkinData data) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "[SkinRestorer] Скин для " + target.getCommandSenderName() + " установлен по ссылке!"));
            }

            @Override
            public void onFailure(String reason) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] " + reason));
            }
        });
    }

    private void handleShorthand(ICommandSender sender, String[] args) {
        String username = args[0];
        String targetName = args.length >= 2 ? args[1] : null;

        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] Поиск скина для \"" + username + "\"..."));
        // First try Mojang, then Ely.by
        SkinService.getInstance().setSkinAsync(target.getUniqueID(), target.getCommandSenderName(), "mojang", username, "classic", new SkinService.SkinCallback() {
            @Override
            public void onSuccess(SkinData data) {
                sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "[SkinRestorer] Скин для " + target.getCommandSenderName() + " установлен из Mojang (" + username + ")!"));
            }

            @Override
            public void onFailure(String reason) {
                // Fallback to Ely.by
                SkinService.getInstance().setSkinAsync(target.getUniqueID(), target.getCommandSenderName(), "ely.by", username, "classic", new SkinService.SkinCallback() {
                    @Override
                    public void onSuccess(SkinData data) {
                        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "[SkinRestorer] Скин для " + target.getCommandSenderName() + " установлен из Ely.by (" + username + ")!"));
                    }

                    @Override
                    public void onFailure(String reason2) {
                        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] Не удалось найти скин для \"" + username + "\" на Mojang или Ely.by."));
                    }
                });
            }
        });
    }

    private EntityPlayerMP resolveTarget(ICommandSender sender, String targetName) {
        if (targetName != null && !targetName.trim().isEmpty()) {
            String cleanTarget = targetName.trim();
            // Self-targeting is always permitted for everyone
            if (!cleanTarget.equalsIgnoreCase(sender.getCommandSenderName())) {
                if (!isOpOrHasPermission(sender, SkinConfig.commandTargetsPermissionLevel)) {
                    sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] У вас нет прав на изменение скинов других игроков!"));
                    return null;
                }
            }

            MinecraftServer server = MinecraftServer.getServer();
            if (server != null && server.getConfigurationManager() != null) {
                EntityPlayerMP player = server.getConfigurationManager().func_152612_a(cleanTarget);
                if (player == null) {
                    sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] Игрок \"" + cleanTarget + "\" не найден или не в сети."));
                    return null;
                }
                return player;
            }
        }

        if (sender instanceof EntityPlayerMP) {
            return (EntityPlayerMP) sender;
        }

        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] Консоль сервера должна явно указывать имя целевого игрока."));
        return null;
    }

    private void sendHelp(ICommandSender sender) {
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "=== Команды SkinRestorer ==="));
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "/skin <ник> " + EnumChatFormatting.GRAY + "- Установить скин по нику (Mojang / Ely.by)"));
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "/skin set mojang <ник> [игрок] " + EnumChatFormatting.GRAY + "- Установить скин из Mojang"));
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "/skin set ely.by <ник> [игрок] " + EnumChatFormatting.GRAY + "- Установить скин из Ely.by"));
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "/skin set web <classic|slim> <url> [игрок] " + EnumChatFormatting.GRAY + "- Установить скин по прямой ссылке"));
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "/skin url <url> [classic|slim] [игрок] " + EnumChatFormatting.GRAY + "- Быстрая ссылка на скин"));
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "/skin update [игрок] " + EnumChatFormatting.GRAY + "- Обновить текущий скин"));
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "/skin clear [игрок] " + EnumChatFormatting.GRAY + "- Сбросить скин на стандартный"));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "set", "clear", "reset", "update", "refresh", "url", "help");
        }
        if (args.length == 2 && "set".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "mojang", "ely.by", "web");
        }
        if (args.length == 3 && "set".equalsIgnoreCase(args[0]) && "web".equalsIgnoreCase(args[1])) {
            return getListOfStringsMatchingLastWord(args, "classic", "slim");
        }
        if ((args.length == 3 && ("mojang".equalsIgnoreCase(args[1]) || "ely.by".equalsIgnoreCase(args[1])))
                || (args.length == 4 && "set".equalsIgnoreCase(args[0]) && "web".equalsIgnoreCase(args[1]))
                || (args.length == 2 && ("clear".equalsIgnoreCase(args[0]) || "reset".equalsIgnoreCase(args[0]) || "update".equalsIgnoreCase(args[0])))) {
            MinecraftServer server = MinecraftServer.getServer();
            if (server != null) {
                if (isOpOrHasPermission(sender, SkinConfig.commandTargetsPermissionLevel)) {
                    return getListOfStringsMatchingLastWord(args, server.getAllUsernames());
                } else {
                    return getListOfStringsMatchingLastWord(args, sender.getCommandSenderName());
                }
            }
        }
        return null;
    }
}
