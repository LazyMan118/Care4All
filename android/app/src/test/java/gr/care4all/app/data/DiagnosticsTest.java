package gr.care4all.app.data;

import static org.junit.Assert.assertEquals;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLog;

import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Στο Logcat γράφεται τι χάλασε και ποτέ ποιον αφορούσε. Τρέχει και στην online, γι' αυτό ζητά μια
 * άδεια εφαρμογή: η δική μας θα άνοιγε σύνδεση με το Firebase και θα την έβρισκαν τα επόμενα tests.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class DiagnosticsTest {

    @Test
    public void report_writesTheKindOfTheError_notItsMessage() {
        Diagnostics.report("Λογαριασμός", new ExecutionException(
                new IllegalStateException("Δεν υπάρχει ο χρήστης aris@example.com")));

        List<ShadowLog.LogItem> lines = ShadowLog.getLogsForTag("Care4All");
        assertEquals(1, lines.size());
        assertEquals("Λογαριασμός: IllegalStateException", lines.get(0).msg);
    }
}
