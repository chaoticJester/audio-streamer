use eframe::egui;
use std::sync::Arc;
use std::sync::atomic::{AtomicBool, Ordering};
use std::thread::{self, JoinHandle};
use crate::stream;

#[derive(Default)]
struct MyEguiApp {
    some_text: String,
    stop_flag: Option<Arc<AtomicBool>>,
    handle: Option<JoinHandle<()>>
}

impl MyEguiApp {
    fn new(__cc: &eframe::CreationContext<'_>) -> Self {
        // Customize egui here with cc.egui_ctx.set_fonts and cc.egui_ctx.set_global_style.
        // Restore app state using cc.storage (requires the "persistence" feature).
        // Use the cc.gl (a glow::Context) to create graphics shaders and buffers that you can use
        // for e.g. egui::PaintCallback.
        Self { some_text: String::from("127.0.0.1:50505"), stop_flag: None, handle: None}
    }
}

impl eframe::App for MyEguiApp {
    fn ui(&mut self, ui: &mut egui::Ui, _frame: &mut eframe::Frame) {
        egui::CentralPanel::default().show(ui, |ui| { 
            ui.heading("PC Speaker");
            ui.text_edit_singleline(&mut self.some_text);
            if self.handle.is_some() {
                let ip_text = format!("Streaming to: {}", &self.some_text);   
                ui.label(ip_text);               
            } else {
                ui.label("Stopped");   
            }
            if self.handle.is_none() && ui.button("Start").clicked() {
                let target = self.some_text.clone();   
                let flag = Arc::new(AtomicBool::new(false));                                  
                let stop_for_thread = flag.clone();                                          
                let handle = thread::spawn(move || {                                      
                    stream::stream(&target, stop_for_thread);
                });
                self.stop_flag = Some(flag);
                self.handle = Some(handle);
            }
            if self.handle.is_some() && ui.button("Stop").clicked() {
                if let Some(flag) = &self.stop_flag {
                    flag.store(true, Ordering::Relaxed);
                }
                if let Some(handle) = self.handle.take() {
                    handle.join().expect("stream thread crashed");
                }
                self.stop_flag = None;
            }
        });
    }
}
pub fn run_gui() {
    let native_options = eframe::NativeOptions::default();
    eframe::run_native("AudioStreamer", native_options, Box::new(|cc| Ok(Box::new(MyEguiApp::new(cc))))).expect("failed to run GUI");
}