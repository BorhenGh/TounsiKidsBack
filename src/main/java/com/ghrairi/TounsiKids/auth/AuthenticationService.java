package com.ghrairi.TounsiKids.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ghrairi.TounsiKids.config.JwtService;
import com.ghrairi.TounsiKids.repository.UserRepository;
import com.ghrairi.TounsiKids.token.Token;
import com.ghrairi.TounsiKids.token.TokenRepository;
import com.ghrairi.TounsiKids.token.TokenType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.crypto.password.PasswordEncoder;
import com.ghrairi.TounsiKids.models.User;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
@Service
public class AuthenticationService {
    private final UserRepository repository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    // Dossier d'upload : propriété upload.path (variable d'environnement UPLOAD_PATH)
    @Value("${upload.path:./uploads}")
    private String uploadPath;

    public AuthenticationService(UserRepository repository, TokenRepository tokenRepository, PasswordEncoder passwordEncoder, JwtService jwtService, AuthenticationManager authenticationManager) {
        this.repository = repository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthenticationResponse register(RegisterRequest request, MultipartFile imageFile) throws IOException {
        String imagePath = saveProfileImage(imageFile);
        var user = User.builder()
                .firstname(request.getFirstname())
                .lastname(request.getLastname())

                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())

                .location(request.getLocation())
                .email(request.getEmail())
                .profileImage(imagePath)
                .role(request.getRole())

                .build();
        var savedUser = repository.save(user);
        var jwtToken = jwtService.generateToken(user);
        var refreshToken = jwtService.generateRefreshToken(user);
        saveUserToken(savedUser, jwtToken);
        return AuthenticationResponse.builder()
                .accessToken(jwtToken)
                .refreshToken(refreshToken)
                .build();
    }


    private String saveProfileImage(MultipartFile imageFile) throws IOException {
        // Dossier où l'image sera sauvegardée (créé s'il n'existe pas)
        File folder = new File(uploadPath);
        if (!folder.isDirectory() && !folder.mkdirs()) {
            throw new IOException("Impossible de créer le dossier d'upload : " + folder.getAbsolutePath());
        }
        // Nom du fichier seul, sans chemin envoyé par le client
        String originalName = imageFile.getOriginalFilename();
        String fileName = new File(originalName == null ? "image" : originalName).getName();

        // Sauvegarder le fichier (chemin absolu : sinon Tomcat l'écrit dans son dossier temporaire)
        File file = new File(folder, fileName);
        imageFile.transferTo(file.getAbsoluteFile());

        return file.getPath(); // Retourner le chemin de l'image pour le stocker dans la base de données
    }
    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );
        var user = repository.findByEmail(request.getEmail())
                .orElseThrow();
        var jwtToken = jwtService.generateToken(user);
        var refreshToken = jwtService.generateRefreshToken(user);
        revokeAllUserTokens(user);
        saveUserToken(user, jwtToken);
        return AuthenticationResponse.builder()
                .accessToken(jwtToken)
                .refreshToken(refreshToken)
                .build();
    }

    private void saveUserToken(User user, String jwtToken) {
        var token = Token.builder()
                .user(user)
                .token(jwtToken)
                .tokenType(TokenType.BEARER)
                .expired(false)
                .revoked(false)
                .build();
        tokenRepository.save(token);
    }

    private void revokeAllUserTokens(User user) {
        var validUserTokens = tokenRepository.findAllValidTokenByUser(Math.toIntExact(user.getId()));
        if (validUserTokens.isEmpty())
            return;
        validUserTokens.forEach(token -> {
            token.setExpired(true);
            token.setRevoked(true);
        });
        tokenRepository.saveAll(validUserTokens);
    }

    public void refreshToken(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {
        final String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        final String refreshToken;
        final String userEmail;
        if (authHeader == null ||!authHeader.startsWith("Bearer ")) {
            return;
        }
        refreshToken = authHeader.substring(7);
        userEmail = jwtService.extractUsername(refreshToken);
        if (userEmail != null) {
            var user = this.repository.findByEmail(userEmail)
                    .orElseThrow();
            if (jwtService.isTokenValid(refreshToken, user)) {
                var accessToken = jwtService.generateToken(user);
                revokeAllUserTokens(user);
                saveUserToken(user, accessToken);
                var authResponse = AuthenticationResponse.builder()
                        .accessToken(accessToken)
                        .refreshToken(refreshToken)
                        .build();
                new ObjectMapper().writeValue(response.getOutputStream(), authResponse);
            }
        }
    }
}
