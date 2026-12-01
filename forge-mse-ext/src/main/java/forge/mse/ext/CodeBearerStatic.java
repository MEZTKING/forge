package forge.mse.ext;

import java.util.Map;

import forge.game.mse.MseStaticPiece;
import forge.game.staticability.StaticAbility;

/**
 * Code bearer's continuous static piece ({@code S:Mode$ Continuous | Affected$ Card.Self | Mse$ code-bearer}):
 * grants Indestructible through Forge's layer system so combat and AI evaluation recognise its immortality.
 */
public final class CodeBearerStatic implements MseStaticPiece {
    @Override
    public String name() {
        return "code-bearer";
    }

    @Override
    public Map<String, String> params(final StaticAbility ability) {
        return Map.of("AddKeyword", "Indestructible");
    }
}
