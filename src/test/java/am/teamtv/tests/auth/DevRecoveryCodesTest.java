package am.teamtv.tests.auth;

import org.testng.Assert;
import org.testng.annotations.Test;

public class DevRecoveryCodesTest {
    @Test
    public void ignoresMissingMalformedAndRepeatedCodes() {
        for (String candidate : new String[]{null, "", "123", "12345", "a234", "1234"}) {
            Assert.assertFalse(DevRecoveryCodes.fresh(candidate, "1234"));
        }
    }

    @Test
    public void acceptsFreshCodesWithLeadingZeros() {
        Assert.assertTrue(DevRecoveryCodes.fresh("0012", null));
        Assert.assertTrue(DevRecoveryCodes.fresh("0001", "0012"));
    }
}
