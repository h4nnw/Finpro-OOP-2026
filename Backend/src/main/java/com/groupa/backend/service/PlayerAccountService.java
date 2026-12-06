package com.groupa.backend.service;

import com.groupa.backend.dto.AccountResponse;
import com.groupa.backend.exception.AccountNotFoundException;
import com.groupa.backend.exception.DuplicateUsernameException;
import com.groupa.backend.model.LeaderBoard;
import com.groupa.backend.model.PlayerAccount;
import com.groupa.backend.repository.LeaderBoardRepository;
import com.groupa.backend.repository.PlayerAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class PlayerAccountService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9 _-]{2,24}$");

    private final PlayerAccountRepository playerAccountRepository;
    private final LeaderBoardRepository leaderBoardRepository;

    public PlayerAccountService(
        PlayerAccountRepository playerAccountRepository,
        LeaderBoardRepository leaderBoardRepository
    ) {
        this.playerAccountRepository = playerAccountRepository;
        this.leaderBoardRepository = leaderBoardRepository;
    }

    /**
     * Validates, trims, and normalizes spacing of a raw username against length and character rules.
     */
    public String validateAndTrimUsername(String rawUsername) {
        String cleaned = (rawUsername != null) ? rawUsername.trim().replaceAll(" +", " ") : "";
        if (!USERNAME_PATTERN.matcher(cleaned).matches()) {
            throw new IllegalArgumentException(
                "Username must be 2-24 characters (letters, numbers, spaces, _ or -)"
            );
        }
        return cleaned;
    }

    @Transactional
    public AccountResponse register(String rawUsername) {
        String username = validateAndTrimUsername(rawUsername);
        String normalized = username.toLowerCase(Locale.ROOT);

        if (playerAccountRepository.existsByNormalizedUsername(normalized)) {
            throw new DuplicateUsernameException("Username already taken: " + username);
        }

        PlayerAccount saved = playerAccountRepository.save(new PlayerAccount(username));
        return toAccountResponse(saved, null);
    }

    @Transactional(readOnly = true)
    public AccountResponse login(String rawUsername) {
        String username = validateAndTrimUsername(rawUsername);
        String normalized = username.toLowerCase(Locale.ROOT);

        PlayerAccount account = playerAccountRepository.findByNormalizedUsername(normalized)
            .orElseThrow(() -> new AccountNotFoundException("Account not found: " + username));

        Integer bestTime = leaderBoardRepository.findByAccount(account)
            .map(LeaderBoard::getPoint)
            .orElse(null);

        return toAccountResponse(account, bestTime);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByUsername(String rawUsername) {
        return login(rawUsername);
    }

    /**
     * Resolves an existing account or creates one if missing so direct score API calls stay compatible.
     */
    @Transactional
    public PlayerAccount getOrCreateAccount(String rawUsername) {
        String username = validateAndTrimUsername(rawUsername);
        String normalized = username.toLowerCase(Locale.ROOT);

        return playerAccountRepository.findByNormalizedUsername(normalized)
            .orElseGet(() -> playerAccountRepository.save(new PlayerAccount(username)));
    }

    private AccountResponse toAccountResponse(PlayerAccount account, Integer highScore) {
        return new AccountResponse(
            account.getAccountId(),
            account.getUsername(),
            highScore,
            account.getCreatedAt()
        );
    }
}
