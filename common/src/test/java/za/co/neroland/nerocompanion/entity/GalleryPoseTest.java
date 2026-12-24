package za.co.neroland.nerocompanion.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

/** An exhibit's pose is saved with it: every pose must read back exactly as written. */
class GalleryPoseTest {

    @Test
    void everyPoseSurvivesSaving() {
        for (GalleryPose pose : List.of(GalleryPose.still(), GalleryPose.asleep(), GalleryPose.napping(),
                GalleryPose.working(CompanionMode.MINE), GalleryPose.charging(), GalleryPose.charging(20),
                GalleryPose.energy(0), GalleryPose.bond(4))) {
            JsonElement saved = GalleryPose.CODEC.encodeStart(JsonOps.INSTANCE, pose).result().orElseThrow();
            assertEquals(pose, GalleryPose.CODEC.parse(JsonOps.INSTANCE, saved).result().orElseThrow());
        }
    }

    @Test
    void anEmptyPoseIsStill() {
        assertEquals(GalleryPose.still(), GalleryPose.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).result()
                .orElseThrow());
    }
}
