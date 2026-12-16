package am.teamtv.tests.vod;

/** VOD player checks (VOD-022 ... VOD-029) on one TV Series title, opened once; see BaseVodPlayerTest. */
public class VodPlayerSeriesTest extends BaseVodPlayerTest {

    @Override
    protected String section() {
        return TV_SERIES;
    }
}
