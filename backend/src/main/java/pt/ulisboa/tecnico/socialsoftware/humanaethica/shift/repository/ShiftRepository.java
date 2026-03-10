package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import jakarta.transaction.Transactional;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;

@Repository
@Transactional
public interface ShiftRepository extends JpaRepository<Shift, Integer> {
    @Query("SELECT e FROM Shift e WHERE e.activity.id = :activityId")
    List<Shift> getShiftsByActivityId(Integer activityId);
}