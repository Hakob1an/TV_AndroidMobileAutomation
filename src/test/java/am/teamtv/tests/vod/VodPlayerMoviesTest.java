package am.teamtv.tests.vod;

/** VOD player checks (VOD-022 ... VOD-029) on one Movies title, opened once; see BaseVodPlayerTest. */
public class VodPlayerMoviesTest extends BaseVodPlayerTest {

    @Override
    protected String section() {
        return MOVIES;
    }
}
