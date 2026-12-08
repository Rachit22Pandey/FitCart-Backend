
package com.fitcart.backend.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "fitCartInfoServlet", urlPatterns = "/fitcart-servlet")
public class FitCartInfoServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/plain;charset=UTF-8");

        response.getWriter().println("Welcome to FitCart!");
        response.getWriter().println(
                "This endpoint is handled by a Java Servlet.");
    }
}