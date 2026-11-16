package am.teamtv.tests.connection_checks;

import am.teamtv.database.DatabaseClient;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DBConnectionTest {

    @Test
    public void verifySubscriptionDatabaseConnection()
            throws Exception {

        DatabaseClient db = new DatabaseClient();

        int result = db.queryOne(
                "subscription_management",
                "SELECT 1 AS result",
                rs -> rs.getInt("result")
        );

        Assert.assertEquals(result, 1);
    }

    @Test
    public void verifyCMDatabaseConnection()
            throws Exception {

        DatabaseClient db = new DatabaseClient();

        int result = db.queryOne(
                "channel_management",
                "SELECT 1 AS result",
                rs -> rs.getInt("result")
        );

        Assert.assertEquals(result, 1);
    }
}
