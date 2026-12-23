/*
 * This file is part of ChatterX, a fork of HuskChat, licensed under the Apache License 2.0.
 *
 *  Copyright (c) William278 <will27528@gmail.com>
 *  Copyright (c) contributors
 *  Copyright (c) ChatterX contributors
 *
 *  Modified by the ChatterX contributors (renamed and updated) from the original HuskChat source.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package com.chatterx.command;

import net.kyori.adventure.text.Component;
import com.chatterx.ChatterX;
import com.chatterx.config.InvalidConfigException;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.MineDownText;
import com.chatterx.util.UpdateChecker;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public class ChatterXCommand extends CommandBase {

    private static final List<String> COMMAND_TAB_ARGUMENTS = List.of("about", "reload", "update");

    private static final String DOCS = "https://github.com/GabiFurBR/ChatterX/wiki";
    private static final String ISSUES = "https://github.com/GabiFurBR/ChatterX/issues";

    private final UpdateChecker updateChecker;
    private final Component aboutMenu;

    public ChatterXCommand(@NotNull ChatterX plugin) {
        super("chatterx", List.of("chatterx"), "[about|reload|update]", plugin);
        this.updateChecker = plugin.getUpdateChecker();
        // ChatterX is a fork: the original author and every contributor stay credited here.
        this.aboutMenu = MineDownText.parse(String.join("\n",
                "[ChatterX](#00fb9a bold) [v" + MineDownText.escape(plugin.getVersion().toString()) + "](gray)",
                "[" + MineDownText.escape(plugin.getPluginDescription()) + "](gray)",
                "[Based on HuskChat by ](gray)[William278](#00fb9a show_text=&7Click to visit website open_url=https://william278.net)",
                "[Contributors: ](gray)[TrueWinter, Ironboundred](white)",
                "[Translators: ](gray)[xF3d3, MalzSmith, Ceddix, Pukejoy_1, XeroLe1er, Wirayuda5620](white)",
                "[[⛏ Documentation]](#00fb9a open_url=" + DOCS + ")  [[❌ Issues]](#ff9f0f open_url=" + ISSUES + ")"
        ));
        this.operatorOnly = true;
    }

    @Override
    public void onExecute(@NotNull OnlineUser player, @NotNull String[] args) {
        if (args.length >= 1) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "about", "info" -> player.sendMessage(aboutMenu);
                case "update" -> updateChecker.check().thenAccept(result -> {
                    if (result.isEmpty()) {
                        player.sendMessage(MineDownText.parse("[ChatterX](#ff7e5e bold) &#ff7e5e&| Could not check for "
                                + "updates. This is ChatterX v" + plugin.getVersion() + "."));
                        return;
                    }
                    if (result.get().isUpToDate()) {
                        plugin.getLocales().sendMessage(player, "up_to_date", plugin.getVersion().toString());
                        return;
                    }
                    plugin.getLocales().sendMessage(player, "update_available",
                            result.get().latest().toString(), plugin.getVersion().toString());
                });
                case "reload" -> {
                    try {
                        plugin.reload();
                        player.sendMessage(MineDownText.parse("[ChatterX](#00fb9a bold) &#00fb9a&| Reloaded config & message files."));
                    } catch (InvalidConfigException e) {
                        final String problem = "Nothing was reloaded. " + e.getMessage();
                        player.sendMessage(MineDownText.parse("[ChatterX](#ff7e5e bold) &#ff7e5e&| "
                                + MineDownText.escape(problem)));
                        if (player.isPlayer()) {
                            plugin.log(Level.WARNING, problem);
                        }
                    }
                }
                default -> plugin.getLocales().sendMessage(player, "error_invalid_syntax", getUsage());
            }
            return;
        }

        player.sendMessage(aboutMenu);
    }

    @Override
    @NotNull
    public List<String> onTabComplete(@NotNull OnlineUser player, @NotNull String[] args) {
        return complete(args, COMMAND_TAB_ARGUMENTS.stream());
    }

}
