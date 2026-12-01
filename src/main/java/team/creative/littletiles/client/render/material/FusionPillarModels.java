package team.creative.littletiles.client.render.material;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/** Supply missing axial faces before Fusion bakes the winning resource-pack models. */
public final class FusionPillarModels {
    private FusionPillarModels() {}

    public static Map<ResourceLocation, Resource> complete(Map<ResourceLocation, Resource> models) {
        Map<ResourceLocation, Resource> replacements = new HashMap<>();
        completeFamily(models, replacements, "chiseled_vertical_marble", List.of("top", "middle", "bottom"), "up", "down");
        completeFamily(models, replacements, "template_vertical_block", List.of("top", "middle", "bottom"), "up", "down");
        completeFamily(models, replacements, "template_horizontal_block", List.of("left", "middle", "right"), "east", "west");
        if (replacements.isEmpty())
            return models;
        var result = new HashMap<>(models);
        result.putAll(replacements);
        return result;
    }

    private static void completeFamily(Map<ResourceLocation, Resource> models, Map<ResourceLocation, Resource> replacements,
            String family, List<String> variants, String positive, String negative) {
        var prefix = "models/block/" + family + "_";
        var donor = read(models.get(ResourceLocation.fromNamespaceAndPath("yuushya", prefix + "none.json")));
        var donorFaces = faces(donor);
        if (donorFaces == null || donorFaces.size() != 6)
            return;
        for (var variant : variants) {
            var id = ResourceLocation.fromNamespaceAndPath("yuushya", prefix + variant + ".json");
            var resource = models.get(id);
            var model = read(resource);
            var faces = faces(model);
            if (faces == null || faces.size() == 6 || !hasLateralFaces(faces, positive, negative))
                continue;
            boolean changed = false;
            for (var side : List.of(positive, negative)) {
                if (faces.has(side) || !(donorFaces.get(side) instanceof JsonObject cap)
                        || !cap.has("cullface") || !cap.get("cullface").isJsonPrimitive() || !side.equals(cap.get("cullface").getAsString())
                        || !cap.has("texture") || !cap.get("texture").isJsonPrimitive())
                    continue;
                var copy = cap.deepCopy();
                String texture = cap.get("texture").getAsString();
                // The template's children bind #all. Marble uses a private top-texture slot.
                if (!(family.startsWith("template_") && texture.equals("#all"))) {
                    String slot = texture.startsWith("#") ? texture.substring(1) : texture;
                    if (!(donor.get("textures") instanceof JsonObject bindings)
                            || !bindings.has(slot) || !bindings.get(slot).isJsonPrimitive()
                            || !(model.get("textures") instanceof JsonObject targetBindings))
                        continue;
                    String resolved = bindings.get(slot).getAsString();
                    String capSlot = "littletiles_cap_" + side;
                    if (resolved.startsWith("#") || targetBindings.has(capSlot))
                        continue;
                    targetBindings.addProperty(capSlot, resolved);
                    copy.addProperty("texture", "#" + capSlot);
                }
                faces.add(side, copy);
                changed = true;
            }
            if (changed) {
                byte[] bytes = model.toString().getBytes(StandardCharsets.UTF_8);
                replacements.put(id, new Resource(resource.source(), () -> new ByteArrayInputStream(bytes), resource::metadata));
            }
        }
    }

    private static boolean hasLateralFaces(JsonObject faces, String positive, String negative) {
        for (var side : List.of("down", "up", "north", "south", "east", "west"))
            if (!side.equals(positive) && !side.equals(negative) && !(faces.get(side) instanceof JsonObject))
                return false;
        return true;
    }

    private static JsonObject read(Resource resource) {
        if (resource == null)
            return null;
        try (var reader = resource.openAsReader()) {
            var json = JsonParser.parseReader(reader);
            return json instanceof JsonObject model ? model : null;
        } catch (IOException | com.google.gson.JsonParseException ignored) {
            return null; // Leave resource error reporting to the normal loader.
        }
    }

    private static JsonObject faces(JsonObject model) {
        if (model == null || !(model.get("elements") instanceof JsonArray elements) || elements.size() != 1
                || !(elements.get(0) instanceof JsonObject cube) || cube.has("rotation")
                || !corner(cube, "from", 0) || !corner(cube, "to", 16))
            return null;
        return cube.get("faces") instanceof JsonObject faces ? faces : null;
    }

    private static boolean corner(JsonObject cube, String key, int coordinate) {
        if (!(cube.get(key) instanceof JsonArray axes) || axes.size() != 3)
            return false;
        for (var axis : axes)
            if (!axis.isJsonPrimitive() || !axis.getAsJsonPrimitive().isNumber() || axis.getAsDouble() != coordinate)
                return false;
        return true;
    }
}
