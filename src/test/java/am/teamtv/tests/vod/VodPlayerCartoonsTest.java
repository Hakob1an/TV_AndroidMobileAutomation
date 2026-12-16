package am.teamtv.tests.vod;

/** VOD player checks (VOD-022 ... VOD-029) on one Cartoons title, opened once; see BaseVodPlayerTest. */
public class VodPlayerCartoonsTest extends BaseVodPlayerTest {

    @Override
    protected String section() {
        return CARTOONS;
    }
}
