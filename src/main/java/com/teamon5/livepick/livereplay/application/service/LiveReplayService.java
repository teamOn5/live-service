package com.teamon5.livepick.livereplay.application.service;

import com.teamon5.livepick.livereplay.application.dto.LiveReplayResult;

public interface LiveReplayService {

  LiveReplayResult acceptRecording(String callbackToken, String streamKey, String recordingPath);
}
