import java.util.HashMap;
import java.util.Map;
import com.google.gson.Gson;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.Buffer;

// Regression case for the generated RequestNetworkController JSON request path.
public class GsonProbe {
    Map<String,Object> getParams() {
        Map<String,Object> values = new HashMap<String,Object>();
        values.put("probe", "FlowSave");
        return values;
    }
    public static void main(String[] args) throws Exception {
        GsonProbe requestNetwork = new GsonProbe();
        RequestBody reqBody = RequestBody.create(MediaType.parse("application/json"), new Gson().toJson(requestNetwork.getParams()));
        Buffer data = new Buffer();
        reqBody.writeTo(data);
        if (!"{\"probe\":\"FlowSave\"}".equals(data.readUtf8())) throw new AssertionError();
        System.out.println("PASS JSON body");
    }
}
