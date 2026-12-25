CP=$(cd nenko-client/nenko-client/forge && gradle -q printCp -Ptarget=$1 | sed -n 's/^CP=//p')
J="$2"
for c in net.minecraft.client.renderer.LevelRenderer net.minecraftforge.client.event.RenderLevelStageEvent 'net.minecraftforge.client.event.RenderLevelStageEvent$Stage' net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext; do
  echo "#### $c"; "$J/bin/javap" -p -cp "$CP" "$c" 2>&1 | grep -iE "class|render[A-Za-z]*\(|submit|lambda\$add|addMain|public|AFTER_" | grep -v "lambda\$[a-z]*\$[0-9]* *(" | cut -c1-600
done
