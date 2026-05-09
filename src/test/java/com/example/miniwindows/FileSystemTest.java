package com.example.miniwindows;

import com.example.miniwindows.fs.VirtualFileSystem;

public class FileSystemTest {
    public void run() {
        VirtualFileSystem fs = new VirtualFileSystem();
        fs.mkdirs("C:\\", "C:\\Projects\\Demo");
        fs.writeFile("C:\\", "C:\\Projects\\Demo\\a.txt", "hello", false);
        Assertions.assertEquals("hello", fs.readFile("C:\\", "C:\\Projects\\Demo\\a.txt"), "read file");
        fs.copy("C:\\", "C:\\Projects\\Demo\\a.txt", "C:\\Projects\\Demo\\b.txt");
        Assertions.assertEquals("hello", fs.readFile("C:\\", "C:\\Projects\\Demo\\b.txt"), "copy file");
        fs.move("C:\\", "C:\\Projects\\Demo\\b.txt", "C:\\Projects\\Demo\\c.txt");
        Assertions.assertTrue(fs.exists("C:\\", "C:\\Projects\\Demo\\c.txt"), "move destination exists");
        Assertions.assertTrue(!fs.exists("C:\\", "C:\\Projects\\Demo\\b.txt"), "move source gone");
        fs.delete("C:\\", "C:\\Projects\\Demo\\c.txt");
        Assertions.assertTrue(!fs.exists("C:\\", "C:\\Projects\\Demo\\c.txt"), "delete works");
        String canonical = fs.canonical("C:\\Projects\\Demo", "..\\Demo\\a.txt");
        Assertions.assertEquals("C:\\Projects\\Demo\\a.txt", canonical, "canonical path");
    }
}
