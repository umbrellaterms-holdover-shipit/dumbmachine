package dumbmachine.ui;

import dumbmachine.telemetry.*;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.nio.file.*;

public final class TelemetryControls {
    private TelemetryControls(){}
    public static VBox create(Window owner,Path db){
        var export=new Button("Export telemetry…");export.setMaxWidth(Double.MAX_VALUE);
        var folder=new Button("Telemetry folder");folder.setMaxWidth(Double.MAX_VALUE);
        var status=new Label();status.setWrapText(true);
        folder.setOnAction(openEvent->{
            Path p=SessionTelemetry.folder();
            try{
                if(p==null||!java.awt.Desktop.isDesktopSupported())throw new IllegalStateException();
                java.awt.Desktop.getDesktop().open(p.toFile());
            }catch(Exception ex){new Alert(Alert.AlertType.INFORMATION,p==null?"Telemetry journal unavailable":p.toAbsolutePath().toString()).show();}
        });
        export.setOnAction(exportEvent->{
            boolean available=TelemetryExport.sevenZip().isPresent();
            var detailed=new CheckBox("Include model exchanges, proposals and generated examples");
            detailed.setWrapText(true);
            var format=new ComboBox<String>();format.getItems().add("JSONL");
            if(available)format.getItems().add(0,"7z (compressed)");
            format.getSelectionModel().selectFirst();
            var note=new Label("Standard telemetry contains request status, token usage, costs, stack traces and session metadata. Detailed telemetry includes private model-visible excerpts and responses. Known OpenRouter keys are redacted; review detailed text before sharing."+(available?"":" 7-Zip not detected; JSONL is available."));note.setWrapText(true);note.setMaxWidth(440);
            var dialog=new Dialog<ButtonType>();dialog.initOwner(owner);dialog.setTitle("Export telemetry");dialog.getDialogPane().setContent(new VBox(10,note,format,detailed));dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
            if(dialog.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            String extension=format.getValue().startsWith("7z")?".7z":".jsonl";
            var chooser=new FileChooser();chooser.setTitle("Save telemetry");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(extension.equals(".7z")?"7-Zip archive":"JSON Lines","*"+extension));
            Path p=SessionTelemetry.folder();
            chooser.setInitialFileName((p==null?"Dumbmachine telemetry":p.getFileName().toString())+extension);
            if(p!=null&&p.getParent()!=null)chooser.setInitialDirectory(p.getParent().toFile());
            var selected=chooser.showSaveDialog(owner);if(selected==null)return;
            Path destination=selected.toPath();if(!destination.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(extension))destination=Path.of(destination.toString()+extension);
            final Path target=destination;boolean full=detailed.isSelected();
            export.setDisable(true);status.setText("Exporting…");
            var task=new Task<Path>(){@Override protected Path call()throws Exception{return TelemetryExport.export(db,target,full);}};
            task.setOnSucceeded(done->{export.setDisable(false);status.setText("Saved: "+task.getValue().getFileName());});
            task.setOnFailed(failed->{export.setDisable(false);status.setText("Export failed: "+task.getException().getClass().getSimpleName()+". Try JSONL.");SessionTelemetry.error("telemetry.export",task.getException());});
            var worker=new Thread(task,"telemetry-export");worker.setDaemon(true);worker.start();
        });
        return new VBox(5,export,folder,status);
    }
}
