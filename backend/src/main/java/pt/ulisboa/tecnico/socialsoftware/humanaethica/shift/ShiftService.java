package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift;

import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.repository.ActivityRepository;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ACTIVITY_NOT_FOUND;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.repository.ShiftRepository;

@Service
public class ShiftService {
    @Autowired
    ShiftRepository shiftRepository;
    @Autowired
    ActivityRepository activityRepository;

    @Transactional
    public ShiftDto createShift(Integer activityId, ShiftDto shiftDto){
        if (activityId == null) throw new HEException(ACTIVITY_NOT_FOUND);
        Activity activity = (Activity) activityRepository.findById(activityId).orElseThrow(() -> new HEException(ACTIVITY_NOT_FOUND, activityId));
        

        Shift shift = new Shift(activity, shiftDto);

        activity.addShift(shift);

        shiftRepository.save(shift);

        return new ShiftDto(shift);
    }

    @Transactional(readOnly = true)
    public List<ShiftDto> getShiftsByActivity(Integer activityId){
        if (activityId == null) throw new HEException(ACTIVITY_NOT_FOUND);
        activityRepository.findById(activityId).orElseThrow(() -> new HEException(ACTIVITY_NOT_FOUND, activityId));

        return shiftRepository.getShiftsByActivityId(activityId).stream()
            .sorted(Comparator.comparing(Shift::getStartTime))
            .map(shift -> new ShiftDto(shift))
            .toList();
    }
}
