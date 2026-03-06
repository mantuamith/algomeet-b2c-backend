//package com.algomeet.userservice.controller;
//
//import com.algomeet.userservice.model.User;
//import lombok.RequiredArgsConstructor;
//import org.springframework.mail.SimpleMailMessage;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.stereotype.Service;
//
//@Service
//@RequiredArgsConstructor
//public class UserInviteService {
//
//    private final JavaMailSender mailSender;
//
//    public void queueInvite(User user) {
//        sendInvite(user); // later we can async this
//    }
//
//    private void sendInvite(User user) {
//
//        SimpleMailMessage msg = new SimpleMailMessage();
//        msg.setTo(user.getEmail());
//        msg.setSubject("Welcome to AlgoMeet");
//
//        msg.setText("""
//                Hello %s,
//
//                Your AlgoMeet account has been created.
//
//                Username: %s
//                Please login and change password.
//
//                Regards,
//                AlgoMeet Admin
//                """.formatted(user.getUsername(), user.getUsername()));
//
//        mailSender.send(msg);
//    }
//}
