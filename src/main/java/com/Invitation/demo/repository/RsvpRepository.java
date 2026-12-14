package com.Invitation.demo.repository;

import com.Invitation.demo.entities.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface RsvpRepository extends JpaRepository<Rsvp, Long> {

}
