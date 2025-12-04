package com.pratham.final_prj;

import android.util.Log;
import okhttp3.*;
import org.json.JSONObject;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class CloudinaryUploader {
    private static final String TAG = "CloudinaryUploader";

    // > Update these if your cloud/preset differ
    private static final String CLOUD_NAME = "diwf0mqwg";
    private static final String UPLOAD_PRESET = "kidsapp";

    private static final String UPLOAD_URL =
            "https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload";

    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    public interface UploadCallback {
        void onSuccess(String secureUrl);
        void onError(String errorMessage);
    }

    /** Upload raw image bytes to Cloudinary (unsigned). Callback runs on OkHttp thread — UI should switch threads. */
    public static void uploadUnsigned(final byte[] imageBytes, final UploadCallback callback) {
        if (imageBytes == null || imageBytes.length == 0) {
            if (callback != null) callback.onError("Empty image data");
            return;
        }

        RequestBody fileBody = RequestBody.create(imageBytes, MediaType.parse("image/jpeg"));
        MultipartBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", "upload.jpg", fileBody)
                .addFormDataPart("upload_preset", UPLOAD_PRESET)
                .addFormDataPart("folder", "kidsapp/profiles")
                .build();

        Request request = new Request.Builder()
                .url(UPLOAD_URL)
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e(TAG, "upload failed", e);
                if (callback != null) callback.onError("Upload failed: " + e.getMessage());
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "(no body)";
                if (!response.isSuccessful()) {
                    Log.e(TAG, "upload bad response: " + response.code() + " / " + body);
                    if (callback != null) callback.onError("Upload failed: " + response.code() + " " + body);
                    return;
                }
                try {
                    JSONObject j = new JSONObject(body);
                    String secureUrl = j.optString("secure_url", null);
                    if (secureUrl == null || secureUrl.isEmpty()) {
                        if (callback != null) callback.onError("Upload succeeded but no secure_url returned");
                    } else {
                        if (callback != null) callback.onSuccess(secureUrl);
                    }
                } catch (Exception ex) {
                    Log.e(TAG, "parse response failed", ex);
                    if (callback != null) callback.onError("Failed to parse upload response");
                }
            }
        });
    }
}
