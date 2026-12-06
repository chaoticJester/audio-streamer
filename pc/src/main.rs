mod stream;
mod gui;
use std::sync::Arc;
use std::sync::atomic::{AtomicBool,Ordering};
use std::thread;


fn main() {
    // let target = std::env::args().nth(1).expect("usage: pc-speaker <ip:port>");
    // let flag = Arc::new(AtomicBool::new(false));
    // let stop_for_thread = flag.clone();
    // let handle = thread::spawn(move || {
    //     stream::stream(&target, stop_for_thread);
    // });
    // let mut input = String::new();
    // println!("Streaming... press Enter to stop");
    // std::io::stdin().read_line(&mut input).expect("failed to read from keyboard");
    // flag.store(true, Ordering::Relaxed);
    // handle.join().expect("stream thread crashed");
    // println!("Stopped");
    gui::run_gui();
}



