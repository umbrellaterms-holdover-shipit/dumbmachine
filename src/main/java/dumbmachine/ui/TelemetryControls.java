package dumbmachine.ui;

import dumbmachine.telemetry.*;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Window;
import java.nio.file.Path;

public final class TelemetryControls {
    private TelemetryControls(){}
    public static VBox create(Window owner,Path db){
        var export=new Button("Pack session telemetry");export.setMaxWidth(Double.MAX_VALUE);
        var folder=new Button("Telemetry folder");folder.setMaxWidth(Double.MAX_VALUE);
        var status=new Label("Detailed recording is automatic.");status.setWrapText(true);
        export.setTooltip(new Tooltip("Compress the current detailed session using 7-Zip or Windows built-in tar.exe; otherwise use JSONL. Deletes the packed JSONL only after byte-for-byte verification. Later events continue in a new part. Includes private model exchanges; review before sharing."));
        folder.setOnAction(openEvent->openFolder());
        export.setOnAction(exportEvent->{
            export.setDisable(true);status.setText("Packing current session…");
            var task=new Task<Path>(){@Override protected Path call()throws Exception{return TelemetryExport.exportCurrent();}};
            task.setOnSucceeded(done->{export.setDisable(false);status.setText((task.getValue().toString().endsWith(".7z")?"Packed and removed source: ":"No compressor found; JSONL: ")+task.getValue().getFileName());openFolder();});
            task.setOnFailed(failed->{export.setDisable(false);status.setText("Packing failed; original JSONL retained.");SessionTelemetry.error("telemetry.pack",task.getException());openFolder();});
            var worker=new Thread(task,"telemetry-pack");worker.setDaemon(true);worker.start();
        });
        return new VBox(5,export,folder,status);
    }
    private static void openFolder(){
        Path p=SessionTelemetry.folder();
        try{
            if(p==null||!java.awt.Desktop.isDesktopSupported())throw new IllegalStateException();
            java.awt.Desktop.getDesktop().open(p.toFile());
        }catch(Exception ex){new Alert(Alert.AlertType.INFORMATION,p==null?"Telemetry journal unavailable":p.toAbsolutePath().toString()).show();}
    }
}
