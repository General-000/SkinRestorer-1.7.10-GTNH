package com.suiranoil.skinrestorer.command;

import java.util.List;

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
            handleShorthand(sender, args);
        }
    }

    private void handleSet(ICommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.RED + "用法: /skin set <mojang|littleskin|ely.by|web> <昵称|url> [玩家]"));
            return;
        }

        String provider = args[1].toLowerCase();

        if ("web".equals(provider)) {
            if (args.length < 4) {
                sender.addChatMessage(
                    new ChatComponentText(EnumChatFormatting.RED + "用法: /skin set web <classic|slim> <url> [玩家]"));
                return;
            }
            String model = args[2].toLowerCase();
            String url = args[3];
            String targetName = args.length >= 5 ? args[4] : null;

            EntityPlayerMP target = resolveTarget(sender, targetName);
            if (target == null) return;

            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] 正在从链接加载皮肤..."));
            SkinService.getInstance().setSkinAsync(
                target.getUniqueID(),
                target.getCommandSenderName(),
                "web",
                url,
                model,
                new SkinService.SkinCallback() {

                    @Override
                    public void onSuccess(SkinData data) {
                        sender.addChatMessage(
                            new ChatComponentText(
                                EnumChatFormatting.GREEN + "[SkinRestorer] 已为 "
                                    + target.getCommandSenderName()
                                    + " 设置自定义链接皮肤（"
                                    + data.getModel()
                                    + "）！"));
                    }

                    @Override
                    public void onFailure(String reason) {
                        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] " + reason));
                    }
                });
            return;
        }

        String username = args[2];
        String targetName = args.length >= 4 ? args[3] : null;

        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "[SkinRestorer] 正在通过 " + provider + " 查找 \"" + username + "\" 的皮肤..."));
        SkinService.getInstance().setSkinAsync(
            target.getUniqueID(),
            target.getCommandSenderName(),
            provider,
            username,
            "classic",
            new SkinService.SkinCallback() {

                @Override
                public void onSuccess(SkinData data) {
                    sender.addChatMessage(
                        new ChatComponentText(
                            EnumChatFormatting.GREEN + "[SkinRestorer] 已为 "
                                + target.getCommandSenderName()
                                + " 更新皮肤（来源："
                                + data.getProvider()
                                + " / "
                                + data.getSkinTarget()
                                + "，"
                                + data.getModel()
                                + (data.hasCustomCape() ? "，含披风" : "")
                                + "）！"));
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
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.GREEN + "[SkinRestorer] 已重置 " + target.getCommandSenderName() + " 的皮肤为默认外观。"));
    }

    private void handleUpdate(ICommandSender sender, String[] args) {
        String targetName = args.length >= 2 ? args[1] : null;
        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "[SkinRestorer] 正在刷新 " + target.getCommandSenderName() + " 的皮肤..."));
        SkinService.getInstance()
            .refreshSkinAsync(target.getUniqueID(), target.getCommandSenderName(), new SkinService.SkinCallback() {

                @Override
                public void onSuccess(SkinData data) {
                    sender.addChatMessage(
                        new ChatComponentText(
                            EnumChatFormatting.GREEN + "[SkinRestorer] 已刷新 "
                                + target.getCommandSenderName()
                                + " 的皮肤（来源："
                                + data.getProvider()
                                + "）！"));
                }

                @Override
                public void onFailure(String reason) {
                    sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] " + reason));
                }
            });
    }

    private void handleUrlShortcut(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.addChatMessage(
                new ChatComponentText(EnumChatFormatting.RED + "用法: /skin url <url> [classic|slim] [玩家]"));
            return;
        }
        String url = args[1];
        String model = (args.length >= 3 && "slim".equalsIgnoreCase(args[2])) ? "slim" : "classic";
        String targetName = args.length >= 4
            ? args[3]
            : (args.length >= 3 && !"slim".equalsIgnoreCase(args[2]) && !"classic".equalsIgnoreCase(args[2])
                ? args[2]
                : null);

        EntityPlayerMP target = resolveTarget(sender, targetName);
        if (target == null) return;

        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] 正在从链接加载皮肤..."));
        SkinService.getInstance().setSkinAsync(
            target.getUniqueID(),
            target.getCommandSenderName(),
            "web",
            url,
            model,
            new SkinService.SkinCallback() {

                @Override
                public void onSuccess(SkinData data) {
                    sender.addChatMessage(
                        new ChatComponentText(
                            EnumChatFormatting.GREEN + "[SkinRestorer] 已为 "
                                + target.getCommandSenderName()
                                + " 设置自定义链接皮肤（"
                                + data.getModel()
                                + "）！"));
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

        sender.addChatMessage(
            new ChatComponentText(EnumChatFormatting.YELLOW + "[SkinRestorer] 正在查找 \"" + username + "\" 的皮肤..."));
        SkinService.getInstance().setSkinAutoAsync(
            target.getUniqueID(),
            target.getCommandSenderName(),
            username,
            new SkinService.SkinCallback() {

                @Override
                public void onSuccess(SkinData data) {
                    sender.addChatMessage(
                        new ChatComponentText(
                            EnumChatFormatting.GREEN + "[SkinRestorer] 已为 "
                                + target.getCommandSenderName()
                                + " 设置皮肤（来源："
                                + data.getProvider()
                                + " / "
                                + data.getSkinTarget()
                                + "，"
                                + data.getModel()
                                + (data.hasCustomCape() ? "，含披风" : "")
                                + "）！"));
                }

                @Override
                public void onFailure(String reason) {
                    sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] " + reason));
                }
            });
    }

    private EntityPlayerMP resolveTarget(ICommandSender sender, String targetName) {
        if (targetName != null && !targetName.trim().isEmpty()) {
            String cleanTarget = targetName.trim();
            if (!cleanTarget.equalsIgnoreCase(sender.getCommandSenderName())) {
                if (!isOpOrHasPermission(sender, SkinConfig.commandTargetsPermissionLevel)) {
                    sender.addChatMessage(
                        new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] 你没有权限修改其他玩家的皮肤！"));
                    return null;
                }
            }

            MinecraftServer server = MinecraftServer.getServer();
            if (server != null && server.getConfigurationManager() != null) {
                EntityPlayerMP player = server.getConfigurationManager().func_152612_a(cleanTarget);
                if (player == null) {
                    sender.addChatMessage(
                        new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] 玩家 \"" + cleanTarget + "\" 不在线。"));
                    return null;
                }
                return player;
            }
        }

        if (sender instanceof EntityPlayerMP) {
            return (EntityPlayerMP) sender;
        }

        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[SkinRestorer] 控制台执行时请指定目标玩家名称。"));
        return null;
    }

    private void sendHelp(ICommandSender sender) {
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "=== SkinRestorer 指令帮助 ==="));
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "/skin <昵称> [玩家] " + EnumChatFormatting.GRAY + "- 自动按配置顺序查找皮肤（Mojang/LittleSkin/Ely.by）"));
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "/skin set mojang <昵称> [玩家] " + EnumChatFormatting.GRAY + "- 使用 Mojang 正版皮肤"));
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "/skin set littleskin <昵称> [玩家] " + EnumChatFormatting.GRAY + "- 使用 LittleSkin 皮肤（支持披风）"));
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "/skin set ely.by <昵称> [玩家] " + EnumChatFormatting.GRAY + "- 使用 Ely.by 皮肤"));
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "/skin url <直链PNG> [classic|slim] [玩家] " + EnumChatFormatting.GRAY + "- 使用自定义图片直链"));
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "/skin update [玩家] " + EnumChatFormatting.GRAY + "- 强制重新拉取刷新当前皮肤"));
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + "/skin clear [玩家] " + EnumChatFormatting.GRAY + "- 清除自定义皮肤恢复默认"));
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "set", "clear", "reset", "update", "refresh", "url", "help");
        }
        if (args.length == 2 && "set".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "mojang", "littleskin", "ely.by", "web");
        }
        if (args.length == 3 && "set".equalsIgnoreCase(args[0]) && "web".equalsIgnoreCase(args[1])) {
            return getListOfStringsMatchingLastWord(args, "classic", "slim");
        }
        if ((args.length == 3
            && ("mojang".equalsIgnoreCase(args[1]) || "littleskin".equalsIgnoreCase(args[1])
                || "ls".equalsIgnoreCase(args[1])
                || "ely.by".equalsIgnoreCase(args[1])))
            || (args.length == 4 && "set".equalsIgnoreCase(args[0]) && "web".equalsIgnoreCase(args[1]))
            || (args.length == 2 && ("clear".equalsIgnoreCase(args[0]) || "reset".equalsIgnoreCase(args[0])
                || "update".equalsIgnoreCase(args[0])
                || "refresh".equalsIgnoreCase(args[0])))) {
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
