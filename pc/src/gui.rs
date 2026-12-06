use eframe::egui;

#[derive(Default)]
struct MyEguiApp {
    some_text: String
}

impl MyEguiApp {
    fn new(__cc: &eframe::CreationContext<'_>) -> Self {
        // Customize egui here with cc.egui_ctx.set_fonts and cc.egui_ctx.set_global_style.
        // Restore app state using cc.storage (requires the "persistence" feature).
        // Use the cc.gl (a glow::Context) to create graphics shaders and buffers that you can use
        // for e.g. egui::PaintCallback.
        Self { some_text: String::from("127.0.0.1:50505") }
    }
}

impl eframe::App for MyEguiApp {
    fn ui(&mut self, ui: &mut egui::Ui, _frame: &mut eframe::Frame) {
        egui::CentralPanel::default().show(ui, |ui| { 
            ui.heading("PC Speaker");
            ui.text_edit_singleline(&mut self.some_text);
            let ip_text = format!("Total: {}", &self.some_text);   
            ui.label(ip_text);               
            if ui.button("Click me").clicked() {
                println!("{}", &self.some_text);
            }
        });
    }
}
pub fn run_gui() {
    let native_options = eframe::NativeOptions::default();
    eframe::run_native("AudioStreamer", native_options, Box::new(|cc| Ok(Box::new(MyEguiApp::new(cc))))).expect("failed to run GUI");
}