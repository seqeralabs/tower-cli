/*
 * Copyright 2021-2026, Seqera.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.seqera.tower.cli.commands.runs.download;

import io.seqera.tower.ApiException;
import io.seqera.tower.ApiResponse;
import io.seqera.tower.cli.commands.runs.AbstractRunsCmd;
import io.seqera.tower.cli.commands.runs.ViewCmd;
import io.seqera.tower.cli.commands.runs.download.enums.RunDownloadFileType;
import io.seqera.tower.cli.exceptions.TowerException;
import io.seqera.tower.cli.responses.Response;
import io.seqera.tower.cli.responses.runs.RunFileDownloaded;
import io.seqera.tower.cli.utils.ResponseHelper;
import io.seqera.tower.cli.utils.TaskLogFiles;
import picocli.CommandLine;

import java.io.File;
import java.io.IOException;

@CommandLine.Command(
        name = "download",
        description = "Download pipeline run files"
)
public class DownloadCmd extends AbstractRunsCmd {

    @CommandLine.Option(names = {"--type"}, description = "Type of file to download. Options: 'stdout' (standard output), 'log' (Nextflow log), 'stderr' (standard error, tasks only), 'timeline' (execution timeline HTML, workflow only), 'fusion' (Fusion log, tasks only), 'tracer' (Fusion tracer log, tasks only), 'snapshots' (Fusion Snapshots log, tasks only). Fusion messages are written to the Fusion logs, not to the task's stdout or stderr. Default: stdout.", defaultValue = "stdout")
    public RunDownloadFileType type;

    @CommandLine.Option(names = {"-t"}, description = "Task numeric identifier. When specified, downloads task-specific files (.command.out, .command.err, .command.log, and the Fusion logs .fusion.log, .fusion/tracer.log, .fusion/snapshots.log). When omitted, downloads workflow-level files (nextflow.log, timeline.html).")
    public Long task;

    @CommandLine.ParentCommand
    ViewCmd parentCommand;

    @Override
    protected Response exec() throws ApiException, IOException {
        Long wspId = workspaceId(parentCommand.workspace.workspace);

        String fileName;
        File file;
        String fusionLog = fusionLogName(type);

        if (task == null) {
            fileName = String.format("nf-%s.txt", parentCommand.id);

            if (type == RunDownloadFileType.log) {
                fileName = String.format("nf-%s.log", parentCommand.id);
            } else if (type == RunDownloadFileType.timeline) {
                fileName = String.format("timeline-%s.html", parentCommand.id);
            } else if (type == RunDownloadFileType.stderr) {
                throw new TowerException("Error file is not available for pipeline's runs");
            } else if (fusionLog != null) {
                throw new TowerException(String.format("The %s is only available for tasks: use -t <task_id>", describe(type)));
            }

            file = workflowsApi().downloadWorkflowLog(parentCommand.id, fileName, wspId);

        } else if (fusionLog != null) {
            file = downloadFusionLog(wspId, fusionLog);
        } else {
            fileName = ".command.out";

            if (type == RunDownloadFileType.log) {
                fileName = ".command.log";
            } else if (type == RunDownloadFileType.stderr) {
                fileName = ".command.err";
            } else if (type == RunDownloadFileType.timeline) {
                throw new TowerException("Timeline file is not available for tasks");
            }

            file = workflowsApi().downloadWorkflowTaskLog(parentCommand.id, task, fileName, wspId);
        }

        return new RunFileDownloaded(file, type);
    }

    /**
     * Downloads one of the task's Fusion logs as text, decompressing it when it is gzip-compressed.
     */
    private File downloadFusionLog(Long wspId, String fileName) throws ApiException, IOException {
        ApiResponse<File> response;
        try {
            response = workflowsApi().downloadWorkflowTaskLogWithHttpInfo(parentCommand.id, task, fileName, wspId);
        } catch (ApiException e) {
            // 404: the task has no such file (e.g. tracer or snapshots off, or not a Fusion task). 400: a Platform
            // that does not serve this file yet (the tracer and snapshots logs need seqeralabs/platform#14377), a run
            // launched with the Nextflow CLI, an unknown task, or a file that cannot be read (a storage permission
            // error, an archived object); Platform's message tells them apart
            if (e.getCode() == 400 && TaskLogFiles.isNotServed(e)) {
                throw new TowerException(String.format("The %s is not available for task %d: this Platform version does not serve %s yet", describe(type), task, fileName));
            }
            if (e.getCode() == 404 || e.getCode() == 400) {
                throw new TowerException(notAvailable(e));
            }
            throw e;
        }
        File file = response.getData();
        // On Azure, Platform reads a missing file as an empty one. Fusion never publishes an empty log
        if (file == null || file.length() == 0) {
            if (file != null) {
                file.delete();
            }
            throw new TowerException(notAvailable(null));
        }
        return TaskLogFiles.isGzip(response, file) ? TaskLogFiles.gunzip(file) : file;
    }

    private String notAvailable(ApiException e) {
        String message = String.format("The %s is not available for task %d", describe(type), task);
        String reason = e != null && e.getResponseBody() != null && !e.getResponseBody().isBlank()
                ? ResponseHelper.decodeMessage(e)
                : null;
        return reason != null && !reason.isBlank() ? String.format("%s (%s)", message, reason) : message;
    }

    /** @return the task file of a Fusion log type, or {@code null} for any other type */
    static String fusionLogName(RunDownloadFileType type) {
        switch (type) {
            case fusion:
                return TaskLogFiles.FUSION_LOG;
            case tracer:
                return TaskLogFiles.FUSION_TRACER_LOG;
            case snapshots:
                return TaskLogFiles.FUSION_SNAPSHOTS_LOG;
            default:
                return null;
        }
    }

    /** Only for the Fusion log types. */
    private static String describe(RunDownloadFileType type) {
        switch (type) {
            case fusion:
                return "Fusion log";
            case tracer:
                return "Fusion tracer log";
            case snapshots:
                return "Fusion Snapshots log";
            default:
                throw new IllegalArgumentException("Not a Fusion log type: " + type);
        }
    }
}
