package db.btvn01.service;

import db.btvn01.dto.EnrollCourseRequest;
import db.btvn01.dto.EnrollmentDetail;
import db.btvn01.model.Course;
import db.btvn01.model.Enrollment;
import db.btvn01.model.Instructor;
import db.btvn01.repository.CourseRepository;
import db.btvn01.repository.EnrollmentRepository;
import db.btvn01.repository.InstructorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {
    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private InstructorRepository instructorRepository;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void enrollsStudentInActiveCourse() {
        Instructor instructor = Instructor.builder().id(10L).name("Instructor").build();
        Course course = Course.builder()
                .id(20L)
                .title("Spring Boot")
                .status("ACTIVE")
                .instructor(instructor)
                .build();
        EnrollCourseRequest request = new EnrollCourseRequest(null, "Student", 20L);

        when(courseRepository.findById(20L)).thenReturn(Optional.of(course));
        when(instructorRepository.findById(10L)).thenReturn(Optional.of(instructor));
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> {
            Enrollment enrollment = invocation.getArgument(0);
            enrollment.setId(30L);
            return enrollment;
        });

        EnrollmentDetail result = enrollmentService.enrollCourse(request);

        assertThat(result.getId()).isEqualTo(30L);
        assertThat(result.getStudentName()).isEqualTo("Student");
        assertThat(result.getCourse()).isSameAs(course);

        ArgumentCaptor<Enrollment> enrollmentCaptor = ArgumentCaptor.forClass(Enrollment.class);
        verify(enrollmentRepository).save(enrollmentCaptor.capture());
        assertThat(enrollmentCaptor.getValue().getStudentName()).isEqualTo("Student");
        assertThat(enrollmentCaptor.getValue().getCourse()).isSameAs(course);
    }

    @Test
    void rejectsEnrollmentWhenCourseDoesNotExist() {
        when(courseRepository.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.enrollCourse(
                new EnrollCourseRequest(null, "Student", 20L)))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Khóa học không tồn tại với ID = 20");

        verifyNoInteractions(instructorRepository, enrollmentRepository);
    }

    @Test
    void rejectsEnrollmentWhenCourseIsNotActive() {
        Course course = Course.builder().id(20L).status("INACTIVE").build();
        when(courseRepository.findById(20L)).thenReturn(Optional.of(course));

        assertThatThrownBy(() -> enrollmentService.enrollCourse(
                new EnrollCourseRequest(null, "Student", 20L)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Khóa học chưa ở trạng thái ACTIVE");

        verifyNoInteractions(instructorRepository, enrollmentRepository);
    }

    @Test
    void rejectsEnrollmentWhenCourseInstructorDoesNotExist() {
        Course course = Course.builder()
                .id(20L)
                .status("ACTIVE")
                .instructorId(10L)
                .build();
        when(courseRepository.findById(20L)).thenReturn(Optional.of(course));
        when(instructorRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.enrollCourse(
                new EnrollCourseRequest(null, "Student", 20L)))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Giảng viên phụ trách khóa học không tồn tại với ID = 10");

        verifyNoInteractions(enrollmentRepository);
    }
}
