import za.co.neroland.gradle.jsonMap

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects, syncModels/genAssets) is za.co.neroland.controller; this
// file holds what NeroCompanion does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // Optional siblings (compileOnly, never bundled): mavenLocal() or their GitHub Packages repositories.
    siblings("neroeconomy", "nerocolonies", "nerofactions", "nerologistics", "nerosecurity", "nerospace")
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    fabricLegacyAccessWidener = { "legacy.accesswidener" }
    legacyItemModels = false
    legacyLootMatchTool = false
    legacyRecipes {
        // Below 1.20.5 an item result has no components, so a capsule recipe that sets the blueprint component is
        // wrapped in nerocompanion:capsule_blueprint, which applies it. The result is already in its pre-1.20.5
        // form ("item" rather than "id") only on those lines.
        transform { json, _ ->
            val r = json["result"]
            val blueprint = if (r is Map<*, *> && r["item"] != null) (r["components"] as Map<*, *>?)?.get("nerocompanion:blueprint") else null
            if (blueprint != null) {
                jsonMap(r).remove("components")
                val recipe = LinkedHashMap(json)
                json.clear()
                json["type"] = "nerocompanion:capsule_blueprint"
                json["recipe"] = recipe
                json["blueprint"] = blueprint
            }
        }
    }

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    rename("1.20.2", """mouseScrolled\(double mx, double my, double scrollX, double scrollY\)""", "mouseScrolled(double mx, double my, double scrollY)")
    rename("1.20.2", """super\.mouseScrolled\(mx, my, scrollX, scrollY\)""", "super.mouseScrolled(mx, my, scrollY)")
    rename("1.20.2", """renderBackground\(GuiGraphics g, int mouseX, int mouseY, float partialTick\)""", "renderBackground(GuiGraphics g)")
    rename("1.21", """getUseDuration\(ItemStack stack, LivingEntity entity\)""", "getUseDuration(ItemStack stack)")
    rename("1.20.5", """\.eyeHeight\([^\n)]+\)""", "")
    rename("1.20.5", """\bprotected ([\w.]+ (?:getRenderShape|getShape|rotate|mirror|neighborChanged|isSignalSource|getSignal|getDirectSignal|hasAnalogOutputSignal|getAnalogOutputSignal|onRemove|updateShape|attack|onProjectileHit|tick|entityInside)\()""", "public \$1")
    rename("1.20.5", """\bprotected InteractionResult useWithoutItem\(BlockState state, Level level, BlockPos pos, Player player,\s*BlockHitResult hit\)""", "public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit)")
    rename("1.20.5", """Item\.TooltipContext context""", "@org.jetbrains.annotations.Nullable net.minecraft.world.level.Level context")
    rename("1.20.5", """ItemStack\.OPTIONAL_CODEC""", "ItemStack.CODEC")
    rename("1.20.5", """\bItemStack\.isSameItemSameComponents\(""", "ItemStack.isSameItemSameTags(")
    rename("1.20.5", """void saveAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "void saveAdditional(\$1)")
    rename("1.20.5", """protected void loadAdditional\(((?:net\.minecraft\.nbt\.)?CompoundTag \w+), (?:net\.minecraft\.core\.)?HolderLookup\.Provider registries\)""", "public void load(\$1)")
    rename("1.20.5", """super\.saveAdditional\((\w+), registries\)""", "super.saveAdditional(\$1)")
    rename("1.20.5", """super\.loadAdditional\((\w+), registries\)""", "super.load(\$1)")
    rename("1.20.5", """CompoundTag getUpdateTag\(HolderLookup\.Provider registries\)""", "CompoundTag getUpdateTag()")
    rename("1.20.5", """super\.getUpdateTag\(registries\)""", "super.getUpdateTag()")
    rename("1.20.5", """Value(Input|Output)\.of\((tag|nbt), registries\)""", "Value\$1.of(\$2, null)")
    rename("1.20.5", """net\.minecraft\.network\.protocol\.common\.custom\.CustomPacketPayload(?= (?:payload|packet)\b)""", "za.co.neroland.nerolandcore.network.legacy.LegacyPayload")
    rename("1.20.5", """\bnet\.minecraft\.core\.Holder<(net\.minecraft\.world\.entity\.ai\.attributes\.Attribute)>""", "\$1")
    rename("1.20.5", """\bPathType\b""", "BlockPathTypes")
    rename("1.20.5", """this\.registryAccess\(\)\.createSerializationContext\(NbtOps\.INSTANCE\)""", "NbtOps.INSTANCE")
    rename("1.20.5", """this\.registryAccess\(\)""", "this.level().registryAccess()")
    rename("1.20.5", """super\.useWithoutItem\(state, level, pos, player, hit\)""", "super.use(state, level, pos, player, hand, hit)")
    rename("1.21", """\bcanBeLeashed\(\)""", "canBeLeashed(net.minecraft.world.entity.player.Player player)")
    rename("1.20.2", """\bAdvancementHolder\b""", "Advancement")
    rename("1.20.2", """getAdvancements\(\)\.get\(id\)""", "getAdvancements().getAdvancement(id)")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    rename("1.21", """\bResourceLocation::parse\b""", "ResourceLocation::new")
    rename("26.1", """\bChunkPos\.containing\(""", "new ChunkPos(")
    rename("26.1", """\.typeHolder\(\)""", ".getItemHolder()")
    rename("1.21.11", """\bnet\.minecraft\.world\.entity\.projectile\.(hurtingprojectile|arrow|throwableitemprojectile)\.""", "net.minecraft.world.entity.projectile.")
    rename("1.21.5", """\.snapTo\(""", ".moveTo(")
    rename("1.21.5", """\.isDarkOutside\(\)""", ".isNight()")
    rename("1.21.2", """\.create\((\w+), EntitySpawnReason\.\w+\)""", ".create(\$1)")
    rename("1.21.2", """\.spawnAtLocation\(\w+, """, ".spawnAtLocation(")
    rename("1.21.2", """\.doHurtTarget\(\w+, """, ".doHurtTarget(")
    rename("1.21.2", """\.hurtServer\(\w+, """, ".hurt(")
    rename("1.21.2", """\.build\(key\)\)""", ".build(key.location().toString()))")
    rename("1.21.5", """\.canSpawnEntitiesInChunk\(""", ".isNaturalSpawningAllowed(")
    rename("1.21.2", """\.getMinY\(\)""", ".getMinBuildHeight()")
    rename("1.21.2", """\bInteractionResult\.SUCCESS_SERVER\b""", "InteractionResult.SUCCESS")
    rename("1.21.2", """\.setId\(key\)""", "")
    rename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", "")
    rename("1.21.6", """\bRenderPipelines\.GUI_TEXTURED\b""", "net.minecraft.client.renderer.RenderType::guiTextured")
    rename("1.21.5", """import net\.minecraft\.client\.renderer\.RenderPipelines;""", "")
    rename("26.1", """\b(g|graphics)\.item\(""", "\$1.renderItem(")
    rename("1.21.11", """import net\.minecraft\.client\.renderer\.rendertype\.RenderTypes;\r?\n""", "")
    rename("1.21.11", """net\.minecraft\.client\.renderer\.rendertype\.RenderType\b""", "net.minecraft.client.renderer.RenderType")
    rename("1.21.11", """\bRenderTypes\.(entity\w*|lines\w*|debug\w*)\(""", "RenderType.\$1(")
    rename("26.1", """net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState""", "net.minecraft.client.renderer.state.CameraRenderState")
    rename("1.21.9", """import net\.minecraft\.client\.renderer\.(?:blockentity\.state\.|feature\.|state\.)?(SubmitNodeCollector|BlockEntityRenderState|ModelFeatureRenderer|CameraRenderState);""", "import za.co.neroland.nerocompanion.client.render.compat.\$1;")
    rename("1.21.9", """import net\.minecraft\.client\.renderer\.item\.ItemStackRenderState;""", "import za.co.neroland.nerocompanion.client.render.compat.ItemStackRenderState;")
    rename("1.21.9", """implements(\s+)BlockEntityRenderer<""", "implements\$1za.co.neroland.nerocompanion.client.render.compat.LegacyBlockEntityRenderer<")
    rename("1.21.9", """\bBlockEntityRenderer\.super\.""", "za.co.neroland.nerocompanion.client.render.compat.LegacyBlockEntityRenderer.super.")
    rename("1.21.9", """\bnet\.minecraft\.client\.input\.(KeyEvent|MouseButtonEvent|MouseButtonInfo)\b""", "za.co.neroland.nerocompanion.client.input.compat.\$1")
    rename("1.21.2", """\bEntitySpawnReason\.SPAWN_ITEM_USE\b""", "MobSpawnType.SPAWN_EGG")
    rename("1.21.2", """\bEntitySpawnReason\b""", "MobSpawnType")
    rename("1.21.6", """\bServerLevel (\w+) = (player|serverPlayer|owner)\.level\(\);""", "ServerLevel \$1 = \$2.serverLevel();")
}
